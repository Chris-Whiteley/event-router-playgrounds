# Manual Testing Guide

This guide is a repeatable manual acceptance test for the Event Router Kafka
Micronaut playground. It verifies annotation discovery, local dispatch, service
capability announcements, late discovery, Kafka delivery, payload serialization,
and source-service identity.

## Scenario

```mermaid
sequenceDiagram
    participant Tester
    participant Orders
    participant Kafka
    participant Notifications
    participant BillingUS

    Tester->>Orders: Start service
    Tester->>Orders: POST /orders/demo
    Orders->>Orders: Handle ORDER_PLACED locally
    Note over Orders: No remote route yet

    Tester->>Notifications: Start service
    Notifications->>Kafka: Announce global ORDER_PLACED handler
    Kafka->>Orders: Deliver capability announcement
    Orders->>Orders: Register Notifications as a remote handler

    Tester->>Orders: POST /orders/demo
    Orders->>Orders: Handle event locally
    Orders->>Kafka: Send event to Notifications
    Kafka->>Notifications: Deliver ORDER_PLACED
    Notifications->>Notifications: Invoke annotated global handler

    Tester->>Notifications: GET /notifications/status
    Notifications-->>Tester: Count, order ID, and source service

    Tester->>BillingUS: Start service in commerce.us
    BillingUS->>Kafka: Announce global ORDER_PLACED handler
    Kafka->>Orders: Deliver capability announcement
    Note over Orders,BillingUS: No route is registered between sibling domains

    Tester->>Orders: POST /orders/demo
    Orders->>Kafka: Send event only to Notifications
    Tester->>BillingUS: GET /billing/status
    BillingUS-->>Tester: handledCount remains zero
```

Orders and Notifications use the `commerce.uk` domain. Billing US uses the
sibling `commerce.us` domain. The applications listen on ports `8081`, `8082`,
and `8083` respectively, and Kafka is exposed on `9092`.

## Prerequisites

- Java 21 is installed.
- Docker Desktop is running.
- The `messaging`, `event-router`, and `event-router-playgrounds` repositories are
  siblings in the same ecosystem directory.

Install the current Messaging and Event Router artifacts into your local Maven
repository before building the playground:

```shell
cd ../messaging
./mvnw clean install

cd ../event-router
./mvnw clean install

cd ../event-router-playgrounds
```

Run the remaining commands from the `event-router-playgrounds` repository root
unless a step says otherwise.

## 1. Start Kafka

```shell
docker compose -f kafka-micronaut/compose.yml up -d
docker compose -f kafka-micronaut/compose.yml ps
```

The `event-router-kafka` container should report `Up`, with port `9092` exposed.

## 2. Build the two applications

```shell
./mvnw \
  -pl kafka-micronaut/orders-service,kafka-micronaut/notifications-service,kafka-micronaut/billing-us-service \
  -am clean package
```

The reactor summary should show `SUCCESS` for `shared-events`, `orders-service`,
`notifications-service`, and `billing-us-service`.

## 3. Start Orders first

Open a terminal in the repository root and run:

```shell
./mvnw -pl kafka-micronaut/orders-service exec:java
```

Wait for Micronaut to report that the server is running on port `8081`.

## 4. Verify local dispatch before discovery

In a separate terminal, dispatch an order while Notifications is not running:

```shell
curl -sS -X POST http://localhost:8081/orders/demo
curl -sS http://localhost:8081/orders/status
```

The dispatch response should contain an `OrderEventHandler` entry under
`localEndpoints`. It should not list `notifications-service` under
`remoteServices`. The status response should have a `handledCount` of at least
one and should contain the dispatched order ID.

This proves that Micronaut discovered the annotated local handler and that local
routing does not depend on another service or on a known remote route.

## 5. Start Notifications later

Open another terminal in the repository root and run:

```shell
./mvnw -pl kafka-micronaut/notifications-service exec:java
```

Wait for Micronaut to report that the server is running on port `8082`.
Notifications announces that it globally handles `ORDER_PLACED`. Orders consumes
that capability announcement and adds a remote route in its in-memory store.

Discovery is asynchronous and may take several seconds. In the Orders output,
the clearest confirmation is a consumed registration containing:

```text
serviceId=notifications-service
handledEvents=[ORDER_PLACED]
```

## 6. Verify remote routing

Dispatch another order:

```shell
curl -sS -X POST http://localhost:8081/orders/demo
```

The response should now contain both the local endpoint and the remote service:

```json
{
  "event": "ORDER_PLACED",
  "orderId": "<generated-order-id>",
  "localEndpoints": ["OrderEventHandler..."],
  "remoteServices": ["notifications-service"]
}
```

Now inspect Notifications:

```shell
curl -sS http://localhost:8082/notifications/status
```

Expected shape:

```json
{
  "handledCount": 1,
  "lastOrderId": "<same-generated-order-id>",
  "lastSourceService": "orders-service"
}
```

Confirm that the two order IDs match. This proves that Orders selected the remote
route, Kafka transported the event, the payload was deserialized correctly, and
Notifications invoked its annotated global handler.

If `remoteServices` is absent, wait a few seconds and dispatch a new order. An
event sent before capability discovery is deliberately not buffered for a route
that the sending service does not yet know about.

## 7. Verify sibling-domain isolation

Open a third application terminal in the repository root and start Billing US:

```shell
./mvnw -pl kafka-micronaut/billing-us-service exec:java
```

Wait for Micronaut to report that the server is running on port `8083`. Billing
US announces that it handles `ORDER_PLACED` globally from `commerce.us`. Orders
will consume that announcement, but it must not create a route between the
sibling `commerce.uk` and `commerce.us` domains.

Confirm the initial Billing US state:

```shell
curl -sS http://localhost:8083/billing/status
```

Expected response:

```json
{
  "handledCount": 0
}
```

Dispatch another order and inspect both remote services:

```shell
curl -sS -X POST http://localhost:8081/orders/demo
curl -sS http://localhost:8082/notifications/status
curl -sS http://localhost:8083/billing/status
```

The Orders response should list `notifications-service` but not
`billing-us-service` under `remoteServices`. Notifications should report the new
order ID, while Billing US must still report:

```json
{
  "handledCount": 0
}
```

This proves that a capability announcement can be observed without becoming a
route when the remote service is outside the sender's domain branch.

## Logging levels

The playground defaults are intended to keep the routing behaviour visible:

- Event Router, Messaging, Micronaut, and playground messages use `INFO`.
- Kafka client internals use `WARN`, hiding routine configuration dumps,
  coordinator discovery, partition assignment, and polling messages.

You can temporarily change the levels when starting either application. For
example, enable Event Router and Messaging diagnostics while keeping Kafka quiet:

```shell
EVENT_ROUTER_LOG_LEVEL=DEBUG \
./mvnw -pl kafka-micronaut/orders-service exec:java
```

Restore Kafka's detailed client output when investigating a broker or consumer
problem:

```shell
KAFKA_LOG_LEVEL=INFO \
./mvnw -pl kafka-micronaut/orders-service exec:java
```

Set both variables when both kinds of detail are needed:

```shell
EVENT_ROUTER_LOG_LEVEL=DEBUG KAFKA_LOG_LEVEL=INFO \
./mvnw -pl kafka-micronaut/orders-service exec:java
```

`ROOT_LOG_LEVEL` can also override the default root level, although this is
rarely necessary for the manual scenario.

## 8. Stop the applications and Kafka

Stop each Micronaut application with `Ctrl+C` in its terminal.

Stop Kafka while preserving its broker data:

```shell
docker compose -f kafka-micronaut/compose.yml down
```

For a completely fresh broker, remove its container and volume:

```shell
docker compose -f kafka-micronaut/compose.yml down -v
```

The `-v` form permanently deletes the playground's retained Kafka data and
should only be used when you intentionally want to reset the scenario.

## Troubleshooting

### Docker is unavailable

Start Docker Desktop, then repeat the Kafka startup commands. Use
`docker compose -f kafka-micronaut/compose.yml ps` to confirm the broker is
running.

### A service dependency cannot be resolved

Reinstall the sibling `messaging` and `event-router` repositories, followed by a
playground build with `-am` as shown above.

### Port 8081 or 8082 is already in use

Stop the earlier application process before restarting the corresponding service.

### Notifications does not receive the event

Check that both services and Kafka are running. Wait for Orders to consume the
Notifications capability announcement, then dispatch a new event. Compare the
generated order ID with `lastOrderId` in the Notifications status response.

### Kafka state affects a repeated test

Use the complete reset command from the shutdown section, restart Kafka, and run
the scenario again. Resetting removes all playground broker data.
