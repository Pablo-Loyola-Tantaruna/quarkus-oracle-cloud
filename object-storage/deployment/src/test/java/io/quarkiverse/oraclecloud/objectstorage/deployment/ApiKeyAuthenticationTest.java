package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.auth.BasicAuthenticationDetailsProvider;
import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.objectstorage.ObjectStorage;
import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

class ApiKeyAuthenticationTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClass(ApiKeyFiles.class))
            .overrideConfigKey("quarkus.oracle-cloud.region", "sa-saopaulo-1")
            .overrideConfigKey("quarkus.oracle-cloud.auth.type", "api-key")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.tenant-id", "ocid1.tenancy.oc1..test")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.user-id", "ocid1.user.oc1..test")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.fingerprint", "00:11")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.private-key-file", ApiKeyFiles.PRIVATE_KEY.toString());

    @Inject
    ObjectStorageClient client;

    @Inject
    ObjectStorage sameClient;

    @Inject
    BasicAuthenticationDetailsProvider authentication;

    @Test
    void usesTheRegionAndTheKey() {
        assertThat(client.getResolvedEndpoint(Map.of())).isEqualTo("https://objectstorage.sa-saopaulo-1.oraclecloud.com");
        assertThat(sameClient).isSameAs(client);
        assertThat(authentication).isInstanceOf(SimpleAuthenticationDetailsProvider.class);
        assertThat(authentication.getKeyId()).isEqualTo("ocid1.tenancy.oc1..test/ocid1.user.oc1..test/00:11");
    }
}
