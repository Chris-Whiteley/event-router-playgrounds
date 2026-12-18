# GraphQL Domain Router starter

A small, copyable Java/Micronaut accelerator: an HTTP client application and a
headless GraphQL provider communicating through Event Router and Kafka. There is
no dependency on the playground parent POM or its scenario code.

## What to copy

Copy this entire graphql-starter directory, including its .mvn directory, mvnw
scripts, parent POM and both modules, into your own project directory. Open the
copied pom.xml in IntelliJ as a Maven project. You can keep only the role you need
by removing the other module from the parent POM.

This starter uses Java 21, Micronaut 4.2.1 and GraphQL Java 24.5. The dependency
versions are in the starter parent POM. Our GraphQL and Event Router artifacts
currently need to be installed locally; they are not assumed to be in Maven Central.

First install these sibling repositories in order (from your ecosystem directory):

```bash
(cd messaging && ./mvnw install)
(cd event-router && ./mvnw -Dmaven.surefire.plugin.version=3.5.2 install)
(cd graphql-domain-router && ./mvnw install)
```

Then, from graphql-starter or your copied directory:

```bash
./mvnw clean install
```

## Run

Start Docker Desktop. If Kafka is already running on localhost:9092, reuse it.
Otherwise, from the starter directory:

```bash
docker compose up -d
```

Start the provider in one terminal:

```bash
./mvnw -pl server exec:java
```

Start the client in another terminal, also from the starter directory:

```bash
./mvnw -pl client exec:java
```

Check discovery in a third terminal:

```bash
curl -s http://localhost:8087/providers | python3 -m json.tool
```

Allow roughly 30 seconds for the underlying Event Router handler discovery to
converge. Wait until starter-server-uk appears with ready:true, then:

```bash
curl -s 'http://localhost:8087/greet?name=Chris' | python3 -m json.tool
```

Expect a COMPLETED provider result from starter.uk, with:

```json
{
  "data": {
    "greeting": "Hello Chris from UK"
  }
}
```

The actual body wraps this GraphQL response in a results list with requestId,
provider identity and status. /greet is a small custom aggregation endpoint, not a
standard GraphQL-over-HTTP endpoint. /providers is also starter application code.

To run the opt-in live smoke test after Kafka, the provider, and the client are
running, execute this from the starter directory:

```bash
python3 scripts/smoke-test.py
```

It polls `/providers` for `starter-server-uk` with `ready: true` for up to 45
seconds, then verifies the `/greet?name=Chris` result from `starter.uk`. It exits
non-zero with a failure message if discovery or any response check fails. This
script is not part of the Maven test lifecycle; the normal Maven tests do not
start Docker or require Kafka.

An empty name (/greet?name=) deliberately exercises service validation. Expect a
COMPLETED GraphQL response with errors and data:null. Calling before discovery
may return an empty results list with failureCode NO_PROVIDER. Client defaults
use a three-second deadline; inspect each provider's status and GraphQL errors.

Stop applications with Ctrl-C. Stop the starter's broker with docker compose down.
This preserves its data volume; do not stop a broker owned by another project.

## Where developers make changes

| File | Responsibility |
| --- | --- |
| server/src/main/resources/graphql/greeting.graphqls | Schema contract |
| server/.../GreetingService.java | Business logic; replace with real service/repository calls |
| server/.../GreetingResolvers.java | GraphQL argument adapters |
| server/.../GraphQlFactory.java | Schema loading and field wiring; one GraphQL bean |
| client/.../GreetingClient.java | Query document, variables and execution options |
| client/.../GreetingController.java | Optional HTTP adapter and discovery display |
| Each module's application.yml | Service identity, domain, broker and role configuration |

Resolvers and services are constructor-injected Micronaut singleton beans. The
schema is loaded from a classpath stream, including inside a JAR. The library
advertises the executable schema automatically; you do not write discovery or
Kafka request/reply handlers. Add more resolvers and SDL files as needed, assembling
one executable schema for the provider.

To turn this into your application:

1. Rename Maven coordinates and the example Java packages.
2. Replace the schema, service logic and resolver field wiring.
3. Update the client's query and variables to match the schema.
4. Give every running instance a unique event-router.service.id and its own domain.
5. Configure your broker address in application.yml or EVENT_ROUTER_KAFKA_BOOTSTRAP_SERVERS.

The client domain starter includes providers at starter.uk and other descendants.
To try multiple providers, launch another server in a separate terminal:

```bash
EVENT_ROUTER_SERVICE_ID=starter-server-us \
EVENT_ROUTER_SERVICE_DOMAIN=starter.us \
STARTER_REGION=US \
./mvnw -pl server exec:java
```

After discovery, the same greeting call should collect UK and US outcomes.
Use ExecutionOptions in GreetingClient to narrow scope to a descendant domain.
Ancestor and sibling query scopes are rejected. A client needs no HTTP server if
it calls GreetingClient from backend code; remove the controller and Netty server
dependency in that case and give its application a headless lifecycle.

Queries are supported. Mutations/subscriptions and cross-provider field composition
are not enabled. A client timeout does not guarantee remote execution is cancelled,
and requests are not automatically retried.

For fuller examples, see [Commerce and network monitoring](https://github.com/Chris-Whiteley/event-router-playgrounds/tree/main/graphql-kafka-micronaut).
For application configuration, results and troubleshooting, see the
[developer guide](https://github.com/Chris-Whiteley/graphql-domain-router/blob/main/docs/developer-guide.md).
Automated checks exercise resource schema execution and errors; a live Kafka run
still needs a Docker-enabled environment.
