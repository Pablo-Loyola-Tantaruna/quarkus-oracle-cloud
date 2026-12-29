package io.quarkiverse.oraclecloud.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;

import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;

@QuarkusTest
@TestProfile(StrictEmulator.Profile.class)
class StrictSignatureTest extends ObjectStorageTest {

    @ConfigProperty(name = "quarkus.oracle-cloud.object-storage.endpoint-override")
    String endpoint;

    /**
     * Shows that the emulator does check signatures. The client gets its HTTP provider from the service loader.
     */
    @Test
    void anUnknownKeyIsRejected() throws Exception {
        try (ObjectStorageClient client = ObjectStorageClient.builder().endpoint(endpoint).build(unknownKey())) {
            assertThatExceptionOfType(BmcException.class)
                    .isThrownBy(() -> client.getNamespace(GetNamespaceRequest.builder().build()))
                    .satisfies(e -> assertThat(e.getStatusCode()).isEqualTo(401));
        }
    }

    private static SimpleAuthenticationDetailsProvider unknownKey() throws NoSuchAlgorithmException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        String key = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        return SimpleAuthenticationDetailsProvider.builder()
                .tenantId("ocid1.tenancy.oc1..unknown")
                .userId("ocid1.user.oc1..unknown")
                .fingerprint("00:11:22:33:44:55:66:77:88:99:aa:bb:cc:dd:ee:ff")
                .privateKeySupplier(() -> new ByteArrayInputStream(key.getBytes(StandardCharsets.US_ASCII)))
                .build();
    }
}
