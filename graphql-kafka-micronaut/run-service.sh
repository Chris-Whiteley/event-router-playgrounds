#!/bin/bash
set -euo pipefail
role="${1:-}"
scenario="${2:-commerce}"
region="${3:-UK}"
script_dir="$(cd "$(dirname "$0")" && pwd)"
repository="$(cd "$script_dir/.." && pwd)"
if [[ "$scenario" != "commerce" && "$scenario" != "network" ]]; then
  echo "Scenario must be commerce or network"; exit 1
fi
case "$role" in
  gateway)
    default_port=8085
    [[ "$scenario" = "network" ]] && default_port=8086
    service_id="${DEMO_SERVICE_ID:-graphql-$scenario-gateway}"
    domain="${DEMO_DOMAIN:-$scenario}"
    ;;
  provider)
    case "$region" in
      UK) suffix=uk ;;
      US) suffix=us ;;
      TX) [[ "$scenario" = "network" ]] || { echo "TX is a network scenario provider"; exit 1; }; suffix=us.texas ;;
      *) echo "Provider region must be UK, US or TX"; exit 1 ;;
    esac
    region_id="$(printf '%s' "$region" | tr '[:upper:]' '[:lower:]')"
    service_id="${DEMO_SERVICE_ID:-graphql-$scenario-$region_id}"
    domain="${DEMO_DOMAIN:-$scenario.$suffix}"
    default_port=0
    ;;
  *) echo "Usage: $0 gateway|provider commerce|network [UK|US|TX]"; exit 1 ;;
esac
cd "$repository"
exec env DEMO_SCENARIO="$scenario" DEMO_REGION="$region" DEMO_SERVICE_ID="$service_id" DEMO_DOMAIN="$domain" \
  GATEWAY_PORT="${GATEWAY_PORT:-$default_port}" \
  ./mvnw -pl "graphql-kafka-micronaut/$role" exec:java
