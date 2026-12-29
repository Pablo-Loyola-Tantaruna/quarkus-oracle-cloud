package io.quarkiverse.oraclecloud.secrets.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.auth.BasicAuthenticationDetailsProvider;
import com.oracle.bmc.http.client.HttpProvider;
import com.oracle.bmc.secrets.SecretsClient;
import com.oracle.bmc.vault.VaultsClient;
import com.oracle.bmc.vault.model.Base64SecretContentDetails;
import com.oracle.bmc.vault.model.CreateSecretDetails;
import com.oracle.bmc.vault.requests.CreateSecretRequest;

import io.quarkiverse.oraclecloud.secrets.runtime.SecretsConfig;
import io.quarkiverse.oraclecloud.secrets.runtime.SecretsCredentialsProvider;
import io.quarkus.credentials.CredentialsProvider;
import io.quarkus.runtime.configuration.ConfigurationException;
import io.quarkus.test.QuarkusExtensionTest;

class CredentialsProviderTest {

    private static final String VAULT = "ocid1.vault.oc1..test";

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.oracle-cloud.devservices.memory-limit", "768M")
            .overrideConfigKey("quarkus.oracle-cloud.secrets.credentials-provider.orders.vault-id", VAULT)
            .overrideConfigKey("quarkus.oracle-cloud.secrets.credentials-provider.orders.secret-name", "orders-password")
            .overrideConfigKey("quarkus.oracle-cloud.secrets.credentials-provider.incomplete.vault-id", VAULT);

    @Inject
    @Named("oracle-cloud-secrets")
    CredentialsProvider provider;

    @Inject
    Instance<SecretsClient> client;

    @Inject
    BasicAuthenticationDetailsProvider authentication;

    @Inject
    HttpProvider httpProvider;

    @ConfigProperty(name = "quarkus.oracle-cloud.secrets.endpoint-override")
    String endpoint;

    @Test
    void readsThePasswordByTheNameOfTheSecret() {
        createSecret("orders-password", "senha é secreta");

        assertThat(provider.getCredentials("orders"))
                .isEqualTo(Map.of(CredentialsProvider.PASSWORD_PROPERTY_NAME, "senha é secreta"));
        assertThat(provider.getCredentialsAsync("orders").await().indefinitely())
                .containsValue("senha é secreta");
    }

    @Test
    void readsThePasswordByTheIdOfTheSecret() {
        String id = createSecret("customers-password", "s3cr3t");

        CredentialsProvider byId = new SecretsCredentialsProvider(new SecretWithId(id), client);

        assertThat(byId.getCredentials("customers")).containsValue("s3cr3t");
    }

    @Test
    void namesThePropertiesThatAreMissing() {
        assertThatExceptionOfType(ConfigurationException.class).isThrownBy(() -> provider.getCredentials("unknown"))
                .withMessageContaining("quarkus.oracle-cloud.secrets.credentials-provider.unknown.secret-id");
        assertThatExceptionOfType(ConfigurationException.class).isThrownBy(() -> provider.getCredentials("incomplete"))
                .withMessageContaining("quarkus.oracle-cloud.secrets.credentials-provider.incomplete.secret-name");
    }

    private String createSecret(String name, String password) {
        String content = Base64.getEncoder().encodeToString(password.getBytes(StandardCharsets.UTF_8));
        try (VaultsClient vaults = VaultsClient.builder().httpProvider(httpProvider).endpoint(endpoint)
                .build(authentication)) {
            return vaults.createSecret(CreateSecretRequest.builder()
                    .createSecretDetails(CreateSecretDetails.builder()
                            .compartmentId(authentication.getKeyId().split("/")[0])
                            .vaultId(VAULT)
                            .keyId("ocid1.key.oc1..test")
                            .secretName(name)
                            .secretContent(Base64SecretContentDetails.builder().content(content).build())
                            .build())
                    .build()).getSecret().getId();
        }
    }

    record SecretWithId(String id) implements SecretsConfig, SecretsConfig.PasswordSecret {

        @Override
        public Optional<URI> endpointOverride() {
            return Optional.empty();
        }

        @Override
        public Map<String, PasswordSecret> credentialsProvider() {
            return Map.of("customers", this);
        }

        @Override
        public Optional<String> secretId() {
            return Optional.of(id);
        }

        @Override
        public Optional<String> vaultId() {
            return Optional.empty();
        }

        @Override
        public Optional<String> secretName() {
            return Optional.empty();
        }
    }
}
