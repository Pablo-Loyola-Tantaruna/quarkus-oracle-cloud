package io.quarkiverse.oraclecloud.secrets.runtime;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Set;

import jakarta.enterprise.inject.Instance;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

import com.oracle.bmc.secrets.SecretsClient;
import com.oracle.bmc.secrets.model.Base64SecretBundleContentDetails;
import com.oracle.bmc.secrets.model.SecretBundle;
import com.oracle.bmc.secrets.requests.GetSecretBundleByNameRequest;
import com.oracle.bmc.secrets.requests.GetSecretBundleRequest;

import io.quarkiverse.oraclecloud.secrets.runtime.SecretsConfig.PasswordSecret;
import io.quarkus.credentials.CredentialsProvider;
import io.quarkus.runtime.configuration.ConfigurationException;

/**
 * Gives a datasource the password that is the content of a secret.
 */
@Singleton
@Named("oracle-cloud-secrets")
public class SecretsCredentialsProvider implements CredentialsProvider {

    private final SecretsConfig config;
    private final Instance<SecretsClient> client;

    /**
     * @param client is only created when a password is needed, so that an application that asks for none needs no settings
     */
    public SecretsCredentialsProvider(SecretsConfig config, Instance<SecretsClient> client) {
        this.config = config;
        this.client = client;
    }

    @Override
    public Map<String, String> getCredentials(String name) {
        Base64SecretBundleContentDetails content = (Base64SecretBundleContentDetails) secret(name).getSecretBundleContent();
        byte[] password = Base64.getDecoder().decode(content.getContent());
        return Map.of(PASSWORD_PROPERTY_NAME, new String(password, StandardCharsets.UTF_8));
    }

    private SecretBundle secret(String name) {
        PasswordSecret secret = config.credentialsProvider().get(name);
        if (secret != null && secret.secretId().isPresent()) {
            return client.get().getSecretBundle(
                    GetSecretBundleRequest.builder().secretId(secret.secretId().get()).build()).getSecretBundle();
        }
        if (secret != null && secret.vaultId().isPresent() && secret.secretName().isPresent()) {
            return client.get().getSecretBundleByName(GetSecretBundleByNameRequest.builder()
                    .vaultId(secret.vaultId().get()).secretName(secret.secretName().get()).build()).getSecretBundle();
        }
        String prefix = "quarkus.oracle-cloud.secrets.credentials-provider." + name + ".";
        throw new ConfigurationException("The credentials provider " + name + " has no secret. Set " + prefix
                + "secret-id, or " + prefix + "vault-id and " + prefix + "secret-name",
                Set.of(prefix + "secret-id", prefix + "vault-id", prefix + "secret-name"));
    }
}
