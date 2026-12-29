package io.quarkiverse.oraclecloud.it;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;

import javax.sql.DataSource;

import jakarta.enterprise.inject.Instance;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.oracle.bmc.vault.VaultsClient;
import com.oracle.bmc.vault.model.Base64SecretContentDetails;
import com.oracle.bmc.vault.model.CreateSecretDetails;
import com.oracle.bmc.vault.requests.CreateSecretRequest;

import io.smallrye.common.annotation.Blocking;

/**
 * A database whose password is only in a secret.
 */
@Path("/database")
@Blocking
public class DatabaseResource {

    private final DataSource dataSource;
    private final Instance<VaultsClient> vaults;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String url;

    @ConfigProperty(name = "quarkus.datasource.username")
    String user;

    @ConfigProperty(name = "compartment-id")
    String compartment;

    @ConfigProperty(name = "quarkus.oracle-cloud.secrets.credentials-provider.database.vault-id")
    String vault;

    @ConfigProperty(name = "quarkus.oracle-cloud.secrets.credentials-provider.database.secret-name")
    String secret;

    public DatabaseResource(DataSource dataSource, Instance<VaultsClient> vaults) {
        this.dataSource = dataSource;
        this.vaults = vaults;
    }

    /**
     * H2 creates the database with the first connection, and only accepts the password of that one afterwards.
     */
    @PUT
    public void create(String password) throws SQLException {
        DriverManager.getConnection(url, user, password).close();
        vaults.get().createSecret(CreateSecretRequest.builder()
                .createSecretDetails(CreateSecretDetails.builder()
                        .compartmentId(compartment)
                        .vaultId(vault)
                        .keyId("ocid1.key.oc1..test")
                        .secretName(secret)
                        .secretContent(Base64SecretContentDetails.builder()
                                .content(Base64.getEncoder().encodeToString(password.getBytes(StandardCharsets.UTF_8)))
                                .build())
                        .build())
                .build());
    }

    @GET
    public String currentUser() throws SQLException {
        try (Connection connection = dataSource.getConnection();
                ResultSet result = connection.createStatement().executeQuery("SELECT CURRENT_USER")) {
            result.next();
            return result.getString(1);
        }
    }
}
