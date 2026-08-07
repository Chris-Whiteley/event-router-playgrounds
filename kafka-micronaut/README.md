# Kafka Micronaut Playground

This playground exercises Event Router using Micronaut and Kafka.

## Applications

| Application | Domain | Initial purpose |
|---|---|---|
| `orders-service` | `commerce.uk` | Publishes order events and handles a local event |
| `notifications-service` | `commerce.uk` | Handles order events in the same domain branch |
| `billing-us-service` | `commerce.us` | Demonstrates sibling-domain isolation |
| `audit-service` | `commerce` | Demonstrates parent/child domain routing |

`shared-events` contains event contracts used by the applications.

## Architecture

```mermaid
flowchart LR
    Tester["Manual test client"]
    Orders["Orders Service<br/>commerce.uk<br/>HTTP 8081"]
    Notifications["Notifications Service<br/>commerce.uk<br/>HTTP 8082"]
    Billing["Billing US Service<br/>commerce.us<br/>HTTP 8083"]
    Kafka[("Kafka<br/>localhost:9092")]

    Tester -->|"POST /orders/demo"| Orders
    Tester -->|"GET /notifications/status"| Notifications
    Tester -->|"GET /billing/status"| Billing
    Notifications -->|"Announces ORDER_PLACED capability"| Kafka
    Billing -->|"Announces ORDER_PLACED capability"| Kafka
    Kafka -->|"Capability registration"| Orders
    Orders -->|"Routes ORDER_PLACED"| Kafka
    Kafka -->|"Delivers event"| Notifications
    Orders -. "No sibling-domain route" .-> Billing
```

Orders handles `ORDER_PLACED` locally. Notifications declares the same event as
a global handler, so its capability is announced through Kafka and dynamically
registered by Orders as a remote route.

Billing US also declares `ORDER_PLACED` globally, but its `commerce.us` domain is
a sibling of `commerce.uk`. Orders can observe the announcement without creating
a route to Billing US, proving that sibling domains remain isolated.

For a complete verification of local dispatch, late service discovery, and
cross-service delivery, follow the [manual testing guide](MANUAL-TESTING.md).

## Intended implementation order

1. Start Kafka.
2. Prove local dispatch in `orders-service`.
3. Prove remote dispatch from orders to notifications.
4. Start services in different orders and observe handler discovery.
5. Add `billing-us-service` to prove sibling isolation.
6. Add `audit-service` to prove parent/child routing.
7. Restart services and observe registration-state reconstruction.
8. Later, run multiple instances of a service to examine discovery subscriptions.

## Local infrastructure

Start the single-node Kafka development broker from this directory:

```shell
docker compose up -d
docker compose ps
```

Stop it without deleting its data:

```shell
docker compose down
```

The playground uses the official Apache Kafka 3.9.1 image and exposes the broker
on `localhost:9092`.

## Run the orders service

First install the sibling `messaging` and `event-router` projects into the local
Maven repository. Then, from the repository root:

```shell
./mvnw -pl kafka-micronaut/orders-service -am package
./mvnw -pl kafka-micronaut/orders-service exec:java
```

Dispatch an order event:

```shell
curl -X POST http://localhost:8081/orders/demo
curl http://localhost:8081/orders/status
```

## Run the notifications service

In a second terminal, from the repository root:

```shell
./mvnw -pl kafka-micronaut/notifications-service -am package
./mvnw -pl kafka-micronaut/notifications-service exec:java
```

The service announces that it handles `ORDER_PLACED` globally. Once Orders has
consumed that announcement, dispatch another demo order and inspect both sides:

```shell
curl -X POST http://localhost:8081/orders/demo
curl http://localhost:8082/notifications/status
```

The Orders response should list `notifications-service` under `remoteServices`,
and Notifications should report the same order ID with an incremented count.

## Run the Billing US service

In a third application terminal, from the repository root:

```shell
./mvnw -pl kafka-micronaut/billing-us-service -am package
./mvnw -pl kafka-micronaut/billing-us-service exec:java
```

Billing US announces the same global event capability from the sibling
`commerce.us` domain. Dispatch another order and inspect its status:

```shell
curl -X POST http://localhost:8081/orders/demo
curl http://localhost:8083/billing/status
```

Orders should continue to list Notifications but not Billing US under
`remoteServices`, and Billing US should retain a handled count of zero.
