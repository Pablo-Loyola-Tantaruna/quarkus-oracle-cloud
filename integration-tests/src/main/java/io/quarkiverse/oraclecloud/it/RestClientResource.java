package io.quarkiverse.oraclecloud.it;

import java.util.List;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

import org.eclipse.microprofile.rest.client.inject.RestClient;

import io.smallrye.common.annotation.Blocking;

/**
 * Calls the application itself, so that the REST client of Quarkus and the OCI SDK are both used.
 */
@Path("/rest-client/{bucket}")
@Blocking
public class RestClientResource {

    private final BucketClient client;

    public RestClientResource(@RestClient BucketClient client) {
        this.client = client;
    }

    @GET
    public List<String> list(String bucket) {
        return client.list(bucket);
    }
}
