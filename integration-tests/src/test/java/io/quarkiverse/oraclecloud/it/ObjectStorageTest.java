package io.quarkiverse.oraclecloud.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class ObjectStorageTest {

    private static final long LARGE = 200L * 1024 * 1024;

    @TestHTTPResource
    URI application;

    private final HttpClient http = HttpClient.newHttpClient();
    private final String bucket = "bucket-" + UUID.randomUUID();

    @Test
    void storesReadsListsAndDeletesAnObject() throws Exception {
        succeeds(send("PUT", "/buckets/" + bucket, BodyPublishers.noBody()));
        String object = "/buckets/" + bucket + "/greeting.txt";
        succeeds(send("PUT", object, BodyPublishers.ofString("Olá, OCI")));

        assertThat(send("GET", object, BodyPublishers.noBody()).body()).isEqualTo("Olá, OCI");
        assertThat(send("GET", "/buckets/" + bucket, BodyPublishers.noBody()).body()).isEqualTo("[\"greeting.txt\"]");
        assertThat(send("GET", "/rest-client/" + bucket, BodyPublishers.noBody()).body()).isEqualTo("[\"greeting.txt\"]");

        succeeds(send("DELETE", object, BodyPublishers.noBody()));
        assertThat(send("GET", "/buckets/" + bucket, BodyPublishers.noBody()).body()).isEqualTo("[]");
        HttpResponse<String> missing = send("GET", object, BodyPublishers.noBody());
        assertThat(missing.statusCode()).isEqualTo(404);
        assertThat(missing.body()).startsWith("ObjectNotFound");
    }

    /**
     * The packaged application runs this with a heap that is smaller than the object.
     */
    @Test
    void streamsALargeObject() throws Exception {
        succeeds(send("PUT", "/buckets/" + bucket, BodyPublishers.noBody()));
        String object = "/buckets/" + bucket + "/large.bin";
        BodyPublisher content = BodyPublishers.fromPublisher(
                BodyPublishers.ofInputStream(() -> new RandomContent(LARGE)), LARGE);
        succeeds(send("PUT", object, content));

        HttpResponse<InputStream> response = http.send(request("GET", object, BodyPublishers.noBody()),
                BodyHandlers.ofInputStream());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(sha256(response.body())).isEqualTo(sha256(new RandomContent(LARGE)));
    }

    private static String sha256(InputStream content) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (content) {
            content.transferTo(new DigestOutputStream(OutputStream.nullOutputStream(), digest));
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void succeeds(HttpResponse<String> response) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(204);
    }

    private HttpResponse<String> send(String method, String path, BodyPublisher body)
            throws IOException, InterruptedException {
        return http.send(request(method, path, body), BodyHandlers.ofString());
    }

    private HttpRequest request(String method, String path, BodyPublisher body) {
        return HttpRequest.newBuilder(application.resolve(path)).method(method, body).build();
    }
}
