package io.github.chriswhiteley.graphqlrouter.playground.scenarios.network;

import java.util.*;

/** Sample business service. Replace this fixed data with a repository in a real application. */
public final class DeviceService {
    private final String region;
    public DeviceService(String region) { this.region = region; }
    public List<Map<String, String>> find(String status) {
        return List.of(Map.of("id", region + "-router", "hostname", region.toLowerCase(Locale.ROOT) + "-router-01",
                        "address", "192.0.2.10", "status", "ONLINE", "lastSeen", "2026-12-13T12:00:00Z"),
                Map.of("id", region + "-switch", "hostname", region.toLowerCase(Locale.ROOT) + "-switch-01",
                        "address", "192.0.2.20", "status", "OFFLINE", "lastSeen", "2026-12-13T11:45:00Z"))
                .stream().filter(device -> status == null || status.equals(device.get("status"))).toList();
    }
}
