package io.quarkiverse.oraclecloud.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class DatabasePasswordTest {

    @TestHTTPResource("/database")
    URI database;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void theDatasourceGetsItsPasswordFromTheSecret() throws Exception {
        assertThat(send("PUT", BodyPublishers.ofString("not in the configuration")).statusCode()).isEqualTo(204);

        assertThat(send("GET", BodyPublishers.noBody()).body()).isEqualTo("ORDERS");
    }

    private HttpResponse<String> send(String method, BodyPublisher body) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(database).method(method, body).build(), BodyHandlers.ofString());
    }
}
