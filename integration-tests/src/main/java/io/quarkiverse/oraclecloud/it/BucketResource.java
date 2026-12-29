package io.quarkiverse.oraclecloud.it;

import java.io.InputStream;
import java.util.List;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.model.CreateBucketDetails;
import com.oracle.bmc.objectstorage.model.ObjectSummary;
import com.oracle.bmc.objectstorage.requests.CreateBucketRequest;
import com.oracle.bmc.objectstorage.requests.DeleteObjectRequest;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;
import com.oracle.bmc.objectstorage.requests.GetObjectRequest;
import com.oracle.bmc.objectstorage.requests.ListObjectsRequest;
import com.oracle.bmc.objectstorage.requests.PutObjectRequest;
import com.oracle.bmc.retrier.RetryConfiguration;

import io.smallrye.common.annotation.Blocking;

@Path("/buckets/{bucket}")
@Blocking
public class BucketResource {

    private final ObjectStorageClient client;
    private final String compartment;

    public BucketResource(ObjectStorageClient client, @ConfigProperty(name = "compartment-id") String compartment) {
        this.client = client;
        this.compartment = compartment;
    }

    @PUT
    public void create(String bucket) {
        client.createBucket(CreateBucketRequest.builder()
                .namespaceName(namespace())
                .createBucketDetails(CreateBucketDetails.builder()
                        .name(bucket)
                        .compartmentId(compartment)
                        .build())
                .build());
    }

    @GET
    public List<String> list(String bucket) {
        return client.listObjects(ListObjectsRequest.builder().namespaceName(namespace()).bucketName(bucket).build())
                .getListObjects().getObjects().stream().map(ObjectSummary::getName).toList();
    }

    /**
     * With a retry the SDK would keep the whole body in memory.
     */
    @PUT
    @Path("/{object}")
    public void put(String bucket, String object, @HeaderParam(HttpHeaders.CONTENT_LENGTH) long length, InputStream body) {
        client.putObject(PutObjectRequest.builder()
                .namespaceName(namespace())
                .bucketName(bucket)
                .objectName(object)
                .contentLength(length)
                .putObjectBody(body)
                .retryConfiguration(RetryConfiguration.NO_RETRY_CONFIGURATION)
                .build());
    }

    @GET
    @Path("/{object}")
    public InputStream get(String bucket, String object) {
        return client.getObject(
                GetObjectRequest.builder().namespaceName(namespace()).bucketName(bucket).objectName(object).build())
                .getInputStream();
    }

    @DELETE
    @Path("/{object}")
    public void delete(String bucket, String object) {
        client.deleteObject(
                DeleteObjectRequest.builder().namespaceName(namespace()).bucketName(bucket).objectName(object).build());
    }

    @ServerExceptionMapper
    public Response error(BmcException e) {
        return Response.status(e.getStatusCode()).entity(e.getServiceCode() + ": " + e.getMessage()).build();
    }

    private String namespace() {
        return client.getNamespace(GetNamespaceRequest.builder().build()).getValue();
    }
}
