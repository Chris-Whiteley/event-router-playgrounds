# GraphQL over Kafka: Commerce and network monitoring

One HTTP gateway submits GraphQL queries over Event Router to headless Micronaut
providers. Providers advertise their executable schemas and return standard
GraphQL data/errors. The gateway collects one outcome per selected provider,
including its service ID and domain. Providers have no HTTP server dependency.

| Scenario | Gateway domain / HTTP port | Provider domains |
| --- | --- | --- |
| Commerce | commerce / 8085 | commerce.uk, commerce.us |
| Network monitoring | network / 8086 | network.uk, network.us, network.us.texas |

These are separate domain trees using the same execution library and Kafka
transport. Each provider supports the complete scenario query; this demo does
not split fields across services or merge their schemas.

## Build

Use Java 21 or newer. Install the sibling Messaging, Event Router and GraphQL
Domain Router artifacts first, then build the applications. From your ecosystem
folder (adjust its path if necessary):

```bash
cd /Users/chriswhiteley/projects/java/event-router-ecosystem
(cd messaging && ./mvnw install)
(cd event-router && ./mvnw -Dmaven.surefire.plugin.version=3.5.2 install)
(cd graphql-domain-router && ./mvnw install)
cd event-router-playgrounds
./mvnw -pl graphql-kafka-micronaut/gateway,graphql-kafka-micronaut/provider -am install
```

## Start Kafka

Reuse the broker from the existing Event Router playground if it is running on
localhost:9092. Otherwise, from event-router-playgrounds:

```bash
docker compose -f graphql-kafka-micronaut/compose.yml up -d
```

Set KAFKA_BOOTSTRAP_SERVERS when using another broker address. Avoid running two
brokers on the same host port. This Compose project has its own Kafka data volume.

## Commerce demonstration

Run each command in a separate terminal, from event-router-playgrounds:

```bash
./graphql-kafka-micronaut/run-service.sh gateway commerce
./graphql-kafka-micronaut/run-service.sh provider commerce UK
./graphql-kafka-micronaut/run-service.sh provider commerce US
```

Check discovery:

```bash
curl -s http://localhost:8085/providers
```

Wait until both providers appear with ready:true. GraphQL advertisements refresh
every three seconds; the underlying Event Router handler discovery can take
roughly 30 seconds to converge after startup. Ready means the execution handler
is registered, not a health-check acknowledgement from Kafka.

Run a query with variables:

```bash
curl -s http://localhost:8085/queries -H 'Content-Type: application/json' \
  -d '{"query":"query Search($term:String!){customerSearch(term:$term){id name country}}","variables":{"term":""}}'
```

Expect two COMPLETED provider outcomes, one UK and one US, each containing its
own GraphQL response. To select only the US provider, add "domain":"commerce.us"
to the request JSON. Scope defaults to the gateway domain and can only narrow.

## Network monitoring demonstration

Run these in separate terminals. They can share the same Kafka broker as Commerce:

```bash
./graphql-kafka-micronaut/run-service.sh gateway network
./graphql-kafka-micronaut/run-service.sh provider network UK
./graphql-kafka-micronaut/run-service.sh provider network US
./graphql-kafka-micronaut/run-service.sh provider network TX
```

After checking http://localhost:8086/providers for three ready providers:

```bash
curl -s http://localhost:8086/queries -H 'Content-Type: application/json' \
  -d '{"query":"{devices(status:OFFLINE){id hostname address status lastSeen}}"}'
```

Expect three outcomes. Adding "domain":"network.us" selects US and Texas;
"domain":"network.us.texas" selects Texas only. The data is fixed demonstration
data, not a connection to real network devices. A Commerce gateway cannot select
the unrelated network domain.

## Modules and API

- scenario-schemas: shared sample executable schemas and data.
- gateway: HTTP adapter using GraphQlClient; GET /providers and POST /queries.
- provider: executable GraphQL engine plus advertiser/server, without HTTP.

POST /queries accepts query, variables, operationName, domain and timeoutMillis
(default 3000). It returns an aggregate with requestId, results and failureCode.
Each result retains provider identity, execution status and its GraphQL response.
This is a custom aggregation endpoint, not a standard GraphQL-over-HTTP /graphql
endpoint. Standard clients would need an adapter for this aggregate format.

Only queries execute in this release. Mutations and subscriptions are explicitly
rejected. Discovery of mutation metadata does not enable mutation execution.
See [manual checks](manual-testing.md) for validation, failure and timeout examples.

Stop each application with Ctrl-C. Stop this demo's broker with:

```bash
docker compose -f graphql-kafka-micronaut/compose.yml down
```

Automated tests cover the schemas, gateway boundary and headless provider.
The library tests exercise actual GraphQL engines over serialized Event Router
envelopes, response collection, discovery and Micronaut wiring. A live Kafka run
must still be checked in a Docker-enabled environment.
