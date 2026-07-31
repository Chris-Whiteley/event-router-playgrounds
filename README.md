# Event Router Playgrounds

Executable playgrounds for proving Event Router behaviour with different
application frameworks and messaging transports.

## Playgrounds

- [`kafka-micronaut`](kafka-micronaut) - Micronaut applications connected by Kafka

## Repository structure

Each playground is a Maven multi-module project beneath the repository-level
aggregator. Playground applications consume released or locally installed Event
Router artifacts in the same way as an external application.

The playgrounds are intentionally separate from the Event Router and Messaging
repositories so they exercise the published integration boundary.
