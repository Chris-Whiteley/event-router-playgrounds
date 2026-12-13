# Manual execution checks

Start the Commerce gateway and both providers as described in [README](README.md),
and wait for both /providers entries to report ready:true.

## GraphQL validation errors

The required term argument is missing:

```bash
curl -s http://localhost:8085/queries -H 'Content-Type: application/json' \
  -d '{"query":"{customerSearch{id name}}"}'
```

Both outcomes are COMPLETED with standard GraphQL errors and no data. COMPLETED
means a GraphQL response arrived; it does not mean every resolver succeeded.
A malformed document or invalid domain scope instead returns HTTP 400 before
execution. An empty provider plan returns an empty results list with NO_PROVIDER.

## Partial failure

```bash
curl -s http://localhost:8085/queries -H 'Content-Type: application/json' \
  -d '{"query":"{customerSearch(term:\"\",failIn:\"US\"){id name country}}"}'
```

The UK response succeeds. The US response contains GraphQL errors and data:null,
since customerSearch is non-null. Both outcomes remain COMPLETED. Application
GraphQL error handling controls the contents of resolver errors.

## Partial timeout

```bash
curl -s http://localhost:8085/queries -H 'Content-Type: application/json' \
  -d '{"query":"{customerSearch(term:\"\",delayIn:\"US\",delayMillis:1000){id name}}","timeoutMillis":200}'
```

Expect a UK response and a US TIMEOUT (increase the timeout slightly on a slow
machine while keeping it below the simulated delay). The late US reply is ignored.
The client deadline does not guarantee remote work is cancelled. There are no
automatic retries.

## Scope and lifecycle

1. Add domain:commerce.uk to a normal JSON request: only UK should be selected.
2. Request domain:network from Commerce: expect HTTP 400.
3. Stop one provider. During its lease, requests can time out or report UNAVAILABLE.
   After the 15-second advertisement lease expires it should disappear from /providers.
4. Restart it. Allow Event Router discovery to converge before expecting ready:true.
5. Launch a provider while a request is running: it participates in later requests,
   not the already frozen response manifest.
6. With Network running, network.us should select US and Texas; network.us.texas
   should select only Texas. network.uk must not receive either narrowed request.

Use unique service IDs for additional instances (DEMO_SERVICE_ID overrides the
launcher default). DEMO_DOMAIN and GATEWAY_PORT can also be overridden. Each
provider prints execution request IDs to its logs; it has no monitoring HTTP port.
