package io.quarkiverse.oraclecloud.common.deployment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.jboss.logging.Logger;
import org.testcontainers.utility.DockerImageName;

import io.floci.testcontainers.oci.FlociOciContainer;
import io.floci.testcontainers.oci.OciConfigProfile;
import io.quarkiverse.oraclecloud.common.runtime.OracleCloudDevServicesConfig;
import io.quarkus.deployment.IsDevServicesSupportedByLaunchMode;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.BuildSteps;
import io.quarkus.deployment.builditem.DevServicesComposeProjectBuildItem;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;
import io.quarkus.deployment.builditem.DevServicesSharedNetworkBuildItem;
import io.quarkus.deployment.builditem.DockerStatusBuildItem;
import io.quarkus.deployment.dev.devservices.DevServicesConfig;
import io.quarkus.devservices.common.ConfigureUtil;
import io.quarkus.devservices.common.StartableContainer;
import io.quarkus.runtime.configuration.ConfigUtils;

/**
 * Starts one Floci OCI emulator for all the services and points their clients to it.
 */
@BuildSteps(onlyIf = { IsDevServicesSupportedByLaunchMode.class, DevServicesConfig.Enabled.class })
class DevServicesProcessor {

    private static final Logger LOG = Logger.getLogger(DevServicesProcessor.class);

    private static final String NAME = "oracle-cloud";
    private static final String REGION = "quarkus.oracle-cloud.region";
    private static final String AUTH = "quarkus.oracle-cloud.auth.";
    private static final String API_KEY = AUTH + "api-key.";
    private static final List<String> AUTHENTICATION = List.of(AUTH + "type", AUTH + "config-file.path",
            AUTH + "config-file.profile", API_KEY + "tenant-id", API_KEY + "user-id", API_KEY + "fingerprint",
            API_KEY + "private-key", API_KEY + "private-key-file");

    @BuildStep
    DevServicesResultBuildItem startEmulator(List<OracleCloudClientBuildItem> clients, OracleCloudDevServicesConfig config,
            DockerStatusBuildItem docker, DevServicesComposeProjectBuildItem compose, DevServicesConfig devServices,
            List<DevServicesSharedNetworkBuildItem> sharedNetwork) {
        List<String> endpoints = clients.stream().map(OracleCloudClientBuildItem::getEndpointProperty).sorted().toList();
        if (endpoints.isEmpty() || !config.enabled() || isConfiguredByTheUser(endpoints)) {
            return null;
        }
        if (!docker.isContainerRuntimeAvailable()) {
            LOG.warnf("The OCI emulator is not started, because no container runtime was found. Set %s and %stype",
                    String.join(", ", endpoints), AUTH);
            return null;
        }
        boolean useSharedNetwork = DevServicesSharedNetworkBuildItem.isSharedNetworkRequired(devServices, sharedNetwork);
        return DevServicesResultBuildItem.owned()
                .feature(NAME)
                .serviceName(NAME)
                .serviceConfig(config)
                .startable(() -> emulator(config, compose.getDefaultNetworkId(), useSharedNetwork))
                .configProvider(applicationConfig(endpoints))
                .build();
    }

    private static boolean isConfiguredByTheUser(List<String> endpoints) {
        List<String> properties = new ArrayList<>(AUTHENTICATION);
        properties.addAll(endpoints);
        return ConfigUtils.isAnyPropertyPresent(properties);
    }

    /**
     * The Docker socket is only for services that start containers, and none of the supported ones does.
     */
    private static StartableContainer<FlociOciContainer> emulator(OracleCloudDevServicesConfig config, String networkId,
            boolean useSharedNetwork) {
        FlociOciContainer container = new FlociOciContainer(
                DockerImageName.parse(config.imageName()).asCompatibleSubstituteFor("floci/floci-oci"))
                .withDockerSocket(false)
                .withEnv(config.containerEnv());
        config.memoryLimit().ifPresent(limit -> container
                .withCreateContainerCmdModifier(command -> command.getHostConfig().withMemory(limit.asLongValue())));
        String host = ConfigureUtil.configureNetwork(container, networkId, useSharedNetwork, NAME);
        return new StartableContainer<>(container, started -> useSharedNetwork
                ? "http://" + host + ":" + FlociOciContainer.PORT
                : started.getEndpoint());
    }

    /**
     * The emulator accepts any key by default, so the application signs with one that was generated for it. The key is given
     * by value, because an application in a container cannot read the file.
     */
    private static Map<String, Function<StartableContainer<FlociOciContainer>, String>> applicationConfig(
            List<String> endpoints) {
        Map<String, Function<StartableContainer<FlociOciContainer>, String>> config = new HashMap<>();
        endpoints.forEach(endpoint -> config.put(endpoint, StartableContainer::getConnectionInfo));
        config.put(AUTH + "type", emulator -> "api-key");
        config.put(API_KEY + "tenant-id", emulator -> profile(emulator).getTenancy());
        config.put(API_KEY + "user-id", emulator -> profile(emulator).getUser());
        config.put(API_KEY + "fingerprint", emulator -> profile(emulator).getFingerprint());
        config.put(API_KEY + "private-key", emulator -> privateKey(profile(emulator)));
        if (!ConfigUtils.isPropertyPresent(REGION)) {
            config.put(REGION, emulator -> profile(emulator).getRegion());
        }
        return config;
    }

    private static OciConfigProfile profile(StartableContainer<FlociOciContainer> emulator) {
        return emulator.getContainer().getConfigProfile();
    }

    private static String privateKey(OciConfigProfile profile) {
        try {
            return Files.readString(profile.getKeyFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
