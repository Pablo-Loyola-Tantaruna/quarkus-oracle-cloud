package io.quarkiverse.oraclecloud.it;

import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.oracle.bmc.auth.BasicAuthenticationDetailsProvider;
import com.oracle.bmc.http.client.HttpProvider;
import com.oracle.bmc.vault.VaultsClient;

/**
 * The client that creates secrets has no extension. The emulator has all the services at the same address.
 */
@Singleton
public class VaultsProducer {

    @Produces
    @Singleton
    VaultsClient client(BasicAuthenticationDetailsProvider authentication, HttpProvider httpProvider,
            @ConfigProperty(name = "quarkus.oracle-cloud.secrets.endpoint-override") String endpoint) {
        return VaultsClient.builder().httpProvider(httpProvider).endpoint(endpoint).build(authentication);
    }

    void close(@Disposes VaultsClient client) {
        client.close();
    }
}
