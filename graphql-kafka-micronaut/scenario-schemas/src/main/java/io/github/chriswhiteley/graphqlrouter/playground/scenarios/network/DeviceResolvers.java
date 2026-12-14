package io.github.chriswhiteley.graphqlrouter.playground.scenarios.network;

import graphql.schema.DataFetchingEnvironment;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.DemoBehaviour;
import java.util.*;

public final class DeviceResolvers {
    private final DeviceService devices;
    private final DemoBehaviour demonstration;
    public DeviceResolvers(DeviceService devices, DemoBehaviour demonstration) {
        this.devices = devices;
        this.demonstration = demonstration;
    }
    public List<Map<String, String>> devices(DataFetchingEnvironment environment) throws InterruptedException {
        demonstration.simulate(environment.getArgument("failIn"), environment.getArgument("delayIn"), environment.getArgument("delayMillis"));
        return devices.find(environment.getArgument("status"));
    }
}
