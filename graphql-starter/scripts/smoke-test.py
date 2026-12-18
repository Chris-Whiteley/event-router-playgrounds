#!/usr/bin/env python3
"""Opt-in live smoke test for the running GraphQL starter client and provider."""

import json
import sys
import time
from urllib.error import HTTPError, URLError
from urllib.request import urlopen


BASE_URL = "http://localhost:8087"
PROVIDER_ID = "starter-server-uk"
DISCOVERY_TIMEOUT_SECONDS = 45
POLL_INTERVAL_SECONDS = 1


class SmokeTestError(RuntimeError):
    pass


def get_json(path, timeout=5):
    with urlopen(f"{BASE_URL}{path}", timeout=timeout) as response:
        if response.status != 200:
            raise SmokeTestError(f"GET {path} returned HTTP {response.status}")
        return json.load(response)


def main():
    deadline = time.monotonic() + DISCOVERY_TIMEOUT_SECONDS
    last_connection_error = None

    while time.monotonic() < deadline:
        try:
            providers = get_json("/providers", timeout=max(0.1, deadline - time.monotonic()))
        except (HTTPError, URLError, TimeoutError, OSError) as error:
            last_connection_error = error
            time.sleep(min(POLL_INTERVAL_SECONDS, max(0, deadline - time.monotonic())))
            continue

        if not isinstance(providers, list):
            raise SmokeTestError("GET /providers did not return a JSON array")
        if any(
            isinstance(provider, dict)
            and provider.get("serviceId") == PROVIDER_ID
            and provider.get("ready") is True
            for provider in providers
        ):
            break
        time.sleep(min(POLL_INTERVAL_SECONDS, max(0, deadline - time.monotonic())))
    else:
        detail = f" Last /providers request failed: {last_connection_error}" if last_connection_error else ""
        raise SmokeTestError(
            f"{PROVIDER_ID} did not become ready within "
            f"{DISCOVERY_TIMEOUT_SECONDS} seconds.{detail}"
        )

    result = get_json("/greet?name=Chris")
    if not isinstance(result, dict):
        raise SmokeTestError("GET /greet did not return a JSON object")
    if result.get("failureCode") is not None:
        raise SmokeTestError(f"GET /greet returned failureCode {result['failureCode']!r}")

    results = result.get("results")
    if not isinstance(results, list):
        raise SmokeTestError("GET /greet response is missing its results array")
    uk_results = [
        item for item in results
        if isinstance(item, dict)
        and item.get("serviceId") == PROVIDER_ID
        and item.get("domain") == "starter.uk"
    ]
    if len(uk_results) != 1:
        raise SmokeTestError(
            f"Expected exactly one result from {PROVIDER_ID} (starter.uk), "
            f"found {len(uk_results)}"
        )

    uk_result = uk_results[0]
    if uk_result.get("status") != "COMPLETED":
        raise SmokeTestError(
            f"Expected starter.uk status COMPLETED, got {uk_result.get('status')!r}"
        )
    if uk_result.get("failureCode") is not None:
        raise SmokeTestError(
            f"starter.uk returned failureCode {uk_result['failureCode']!r}"
        )

    response = uk_result.get("response")
    if not isinstance(response, dict):
        raise SmokeTestError("starter.uk result is missing its GraphQL response object")
    errors = response.get("errors", [])
    if errors:
        raise SmokeTestError(f"starter.uk GraphQL response contains errors: {errors!r}")
    greeting = response.get("data", {}).get("greeting") if isinstance(response.get("data"), dict) else None
    if greeting != "Hello Chris from UK":
        raise SmokeTestError(
            f"Expected greeting 'Hello Chris from UK', got {greeting!r}"
        )

    print("Smoke test passed: starter.uk returned COMPLETED with the expected greeting and no errors.")


if __name__ == "__main__":
    try:
        main()
    except (
        SmokeTestError,
        HTTPError,
        URLError,
        TimeoutError,
        OSError,
        json.JSONDecodeError,
        UnicodeError,
    ) as error:
        print(f"Smoke test failed: {error}", file=sys.stderr)
        sys.exit(1)
