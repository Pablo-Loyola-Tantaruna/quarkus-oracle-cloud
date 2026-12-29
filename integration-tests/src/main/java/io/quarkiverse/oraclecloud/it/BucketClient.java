package io.quarkiverse.oraclecloud.it;

import java.util.List;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "buckets")
@Path("/buckets/{bucket}")
public interface BucketClient {

    @GET
    List<String> list(String bucket);
}
