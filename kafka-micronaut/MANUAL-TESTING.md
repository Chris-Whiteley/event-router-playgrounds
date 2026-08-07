# Manual Testing Guide

This guide is a repeatable manual acceptance test for the Event Router Kafka
Micronaut playground. It verifies annotation discovery, local dispatch, service
capability announcements, late discovery, Kafka delivery, payload serialization,
source-service identity, sibling isolation, and bidirectional parent/child routing.

## Scenario

```mermaid
sequenceDiagram
    participant Tester
    participant Orders
    participant Kafka
    participant Notifications
    participant BillingUS
    participant Audit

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

    Tester->>Audit: Start service in parent commerce domain
    Audit->>Kafka: Announce global ORDER_PLACED handler
    Kafka->>Orders: Deliver capability announcement
    Orders->>Orders: Register Audit as a remote handler

    Tester->>Orders: POST /orders/demo
    Orders->>Kafka: Send event to Notifications and Audit
    Kafka->>Audit: Deliver ORDER_PLACED
    Audit->>Audit: Invoke annotated global handler
    Tester->>Audit: GET /audit/status
    Audit-->>Tester: Count, order ID, and source service

    Notifications->>Kafka: Announce global AUDIT_REQUESTED handler
    BillingUS->>Kafka: Announce global AUDIT_REQUESTED handler
    Kafka->>Audit: Deliver capability announcements
    Audit->>Audit: Register both child services as remote handlers

    Tester->>Audit: POST /audit/requests
    Audit->>Kafka: Send AUDIT_REQUESTED to both child domains
    Kafka->>Notifications: Deliver AUDIT_REQUESTED
    Kafka->>BillingUS: Deliver AUDIT_REQUESTED
    Tester->>Notifications: GET /notifications/status
    Tester->>BillingUS: GET /billing/status
    Notifications-->>Tester: Matching request ID and audit-service source
    BillingUS-->>Tester: Matching request ID and audit-service source
```

Orders and Notifications use the `commerce.uk` domain. Billing US uses the
sibling `commerce.us` domain, while Audit uses their parent `commerce` domain.
The applications listen on ports `8081` through `8084` respectively, and Kafka
is exposed on `9092`.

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

## 2. Build the applications

```shell
./mvnw \
  -pl kafka-micronaut/orders-service,kafka-micronaut/notifications-service,kafka-micronaut/billing-us-service,kafka-micronaut/audit-service \
  -am clean package
```

The reactor summary should show `SUCCESS` for `shared-events`, `orders-service`,
`notifications-service`, `billing-us-service`, and `audit-service`.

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

## 8. Verify child-to-parent routing

Open a fourth application terminal in the repository root and start Audit:

```shell
./mvnw -pl kafka-micronaut/audit-service exec:java
```

Wait for Micronaut to report that the server is running on port `8084`. Audit
announces that it handles `ORDER_PLACED` globally from the parent `commerce`
domain. Orders in `commerce.uk` should register Audit because parent and child
domains belong to the same branch.

Confirm the initial Audit state:

```shell
curl -sS http://localhost:8084/audit/status
```

Expected response:

```json
{
  "handledCount": 0
}
```

After Orders consumes the Audit capability announcement, dispatch another order
and inspect all three remote services:

```shell
curl -sS -X POST http://localhost:8081/orders/demo
curl -sS http://localhost:8082/notifications/status
curl -sS http://localhost:8083/billing/status
curl -sS http://localhost:8084/audit/status
```

The Orders response should list exactly the two permitted destinations:

```json
{
  "event": "ORDER_PLACED",
  "orderId": "<generated-order-id>",
  "localEndpoints": ["OrderEventHandler..."],
  "remoteServices": ["audit-service", "notifications-service"]
}
```

Notifications and Audit should both report the same generated order ID and
`orders-service` as the source. Billing US must remain unchanged with a handled
count of zero.

This dispatch proves same-domain routing, child-to-parent routing,
sibling-domain isolation, and fan-out to multiple permitted destinations.

## 9. Verify parent-to-children fan-out

Notifications and Billing US both announce global `AUDIT_REQUESTED` handlers.
Because Audit belongs to their common parent `commerce` domain, it should create
routes into both the `commerce.uk` and `commerce.us` child branches. Allow a few
seconds for Audit to consume both capability announcements, then publish an
audit request:

```shell
curl -sS -X POST http://localhost:8084/audit/requests
```

Expected response shape:

```json
{
  "event": "AUDIT_REQUESTED",
  "requestId": "<generated-request-id>",
  "remoteServices": ["billing-us-service", "notifications-service"]
}
```

There is no local Audit handler for this event, so an empty `localEndpoints`
value may be omitted from the response.

Inspect both child services:

```shell
curl -sS http://localhost:8082/notifications/status
curl -sS http://localhost:8083/billing/status
```

Both responses should report an `auditRequestHandledCount` of at least one,
the same generated value under `lastAuditRequestId`, and `audit-service` under
`lastAuditRequestSourceService`. Billing's order `handledCount` should still be
zero: it received the audit request from the parent, not the order event from
its `commerce.uk` sibling.

This proves genuine parent-to-children fan-out across both regional branches.
It does not weaken sibling isolation: the allowed route originates at their
common parent domain.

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

## 10. Stop the applications and Kafka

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

### Port already in use

Stop the earlier application process before restarting the corresponding service.

### Notifications does not receive the event

Check that both services and Kafka are running. Wait for Orders to consume the
Notifications capability announcement, then dispatch a new event. Compare the
generated order ID with `lastOrderId` in the Notifications status response.

### Kafka state affects a repeated test

Use the complete reset command from the shutdown section, restart Kafka, and run
the scenario again. Resetting removes all playground broker data.
