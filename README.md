# Event Router Playgrounds

Executable playgrounds for proving Event Router behaviour with different
application frameworks and messaging transports.

## Video walkthrough

[Watch or download the Event Router playground demonstration](https://github.com/Chris-Whiteley/event-router-playgrounds/releases/download/demo-v1/event-router-demonstration.mp4)
for a 12-minute walkthrough of the architecture, application code, domain
routing rules, sibling isolation, and parent-to-children fan-out.

The video and its release notes are also available from the
[`demo-v1` release](https://github.com/Chris-Whiteley/event-router-playgrounds/releases/tag/demo-v1).

## Getting started

Copy the [minimal GraphQL starter](graphql-starter) for a small client/provider
application with resource-based SDL, separate resolvers and services, and Kafka
transport. It builds independently of this repository parent.

## Playgrounds

- [`kafka-micronaut`](kafka-micronaut) - Micronaut applications connected by Kafka
- [`graphql-kafka-micronaut`](graphql-kafka-micronaut) - GraphQL Commerce and network-monitoring queries through an HTTP gateway and headless Kafka providers

## Repository structure

Each playground is a Maven multi-module project beneath the repository-level
aggregator. Playground applications consume released or locally installed Event
Router artifacts in the same way as an external application.

The playgrounds are intentionally separate from the Event Router and Messaging
repositories so they exercise the published integration boundary.
