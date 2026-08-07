# Kafka Micronaut Playground

This playground exercises Event Router using Micronaut and Kafka.

## Applications

| Application | Domain | Initial purpose |
|---|---|---|
| `orders-service` | `commerce.uk` | Publishes order events and handles a local event |
| `notifications-service` | `commerce.uk` | Handles orders and company-wide audit requests |
| `billing-us-service` | `commerce.us` | Demonstrates sibling isolation and receives parent requests |
| `audit-service` | `commerce` | Receives child events and fans audit requests out to child domains |

`shared-events` contains event contracts used by the applications.

## Architecture

```mermaid
flowchart LR
    Tester["Manual test client"]
    Orders["Orders Service<br/>commerce.uk<br/>HTTP 8081"]
    Notifications["Notifications Service<br/>commerce.uk<br/>HTTP 8082"]
    Billing["Billing US Service<br/>commerce.us<br/>HTTP 8083"]
    Audit["Audit Service<br/>commerce<br/>HTTP 8084"]
    Kafka[("Kafka<br/>localhost:9092")]

    Tester -->|"POST /orders/demo"| Orders
    Tester -->|"GET /notifications/status"| Notifications
    Tester -->|"GET /billing/status"| Billing
    Tester -->|"POST /audit/requests"| Audit
    Notifications -->|"Announces ORDER_PLACED and AUDIT_REQUESTED"| Kafka
    Billing -->|"Announces ORDER_PLACED and AUDIT_REQUESTED"| Kafka
    Audit -->|"Announces ORDER_PLACED capability"| Kafka
    Kafka -->|"Capability registration"| Orders
    Orders -->|"Routes ORDER_PLACED"| Kafka
    Kafka -->|"Delivers event"| Notifications
    Kafka -->|"Delivers event"| Audit
    Orders -. "No sibling-domain route" .-> Billing
    Audit -->|"Routes AUDIT_REQUESTED"| Kafka
    Kafka -->|"Delivers audit request"| Notifications
    Kafka -->|"Delivers audit request"| Billing
```

Orders handles `ORDER_PLACED` locally. Notifications declares the same event as
a global handler, so its capability is announced through Kafka and dynamically
registered by Orders as a remote route.

Billing US announces that it handles `ORDER_PLACED`. However, because
`commerce.us` and `commerce.uk` are sibling domains, Orders does not create a
route to Billing US and no order events are sent to it.

Audit declares the same global handler in the parent `commerce` domain. Because
`commerce` and `commerce.uk` are in the same domain branch, Orders creates a
route to Audit and sends each order event to both Notifications and Audit.

Notifications and Billing US also declare global `AUDIT_REQUESTED` handlers.
When Audit publishes that event from `commerce`, the parent domain can route it
down into both the `commerce.uk` and `commerce.us` child branches. This provides
a genuine parent-to-children fan-out while preserving direct sibling isolation.

For a complete verification of local dispatch, late service discovery, and
cross-service delivery, follow the [manual testing guide](MANUAL-TESTING.md).

## Intended implementation order

1. Start Kafka.
2. Prove local dispatch in `orders-service`.
3. Prove remote dispatch from orders to notifications.
4. Start services in different orders and observe handler discovery.
5. Add `billing-us-service` to prove sibling isolation.
6. Add `audit-service` to prove child-to-parent routing.
7. Publish an audit request to prove parent-to-children fan-out.
8. Restart services and observe registration-state reconstruction.
9. Later, run multiple instances of a service to examine discovery subscriptions.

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

## Run the Audit service

In a fourth application terminal, from the repository root:

```shell
./mvnw -pl kafka-micronaut/audit-service -am package
./mvnw -pl kafka-micronaut/audit-service exec:java
```

Audit announces the same global event capability from the parent `commerce`
domain. Dispatch another order and inspect the resulting fan-out:

```shell
curl -X POST http://localhost:8081/orders/demo
curl http://localhost:8082/notifications/status
curl http://localhost:8083/billing/status
curl http://localhost:8084/audit/status
```

Orders should list Notifications and Audit under `remoteServices`. Both should
report the dispatched order ID, while Billing US should remain at zero.

Now publish a company-wide audit request from the parent domain:

```shell
curl -X POST http://localhost:8084/audit/requests
curl http://localhost:8082/notifications/status
curl http://localhost:8083/billing/status
```

The Audit response should list Notifications and Billing US under
`remoteServices`. Their status responses should contain the same audit request
ID and identify `audit-service` as its source.
