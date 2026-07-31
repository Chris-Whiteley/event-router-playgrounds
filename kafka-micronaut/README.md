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

## Intended implementation order

1. Start Kafka.
2. Prove local dispatch in `orders-service`.
3. Prove remote dispatch from orders to notifications.
4. Start services in different orders and observe handler discovery.
5. Add `billing-us-service` to prove sibling isolation.
6. Add `audit-service` to prove parent/child routing.
7. Restart services and observe registration-state reconstruction.
8. Later, run multiple instances of a service to examine discovery subscriptions.
