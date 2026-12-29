package io.quarkiverse.oraclecloud.it;

import java.util.List;
import java.util.Map;

import org.testcontainers.utility.MountableFile;

import io.floci.testcontainers.oci.FlociOciContainer;
import io.floci.testcontainers.oci.OciConfigProfile;
import io.floci.testcontainers.oci.config.AuthConfig.SignatureVerification;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import io.quarkus.test.junit.QuarkusTestProfile;

/**
 * An emulator that only accepts requests signed with the key of the application.
 */
public class StrictEmulator implements QuarkusTestResourceLifecycleManager {

    private static final String KEY = "/keys/application.pem";
    private static final long MEMORY = 768L * 1024 * 1024;

    private final FlociOciContainer container = new FlociOciContainer("floci/floci-oci:0.9.1")
            .withDockerSocket(false)
            .withCreateContainerCmdModifier(command -> command.getHostConfig().withMemory(MEMORY))
            .withAuthConfig(auth -> auth.signatureVerification(SignatureVerification.STRICT).trustedPublicKeys(List.of(KEY)));

    @Override
    public Map<String, String> start() {
        OciConfigProfile profile = container.getConfigProfile();
        container.withCopyFileToContainer(MountableFile.forHostPath(profile.getKeyFile(), 0644), KEY).start();
        return Map.of(
                "compartment-id", profile.getTenancy(),
                "quarkus.oracle-cloud.object-storage.endpoint-override", container.getEndpoint(),
                "quarkus.oracle-cloud.secrets.endpoint-override", container.getEndpoint(),
                "quarkus.oracle-cloud.auth.type", "config-file",
                "quarkus.oracle-cloud.auth.config-file.path", profile.writeConfigFile().toString());
    }

    @Override
    public void stop() {
        container.stop();
    }

    public static class Profile implements QuarkusTestProfile {

        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("quarkus.devservices.enabled", "false");
        }

        @Override
        public List<TestResourceEntry> testResources() {
            return List.of(new TestResourceEntry(StrictEmulator.class));
        }
    }
}
