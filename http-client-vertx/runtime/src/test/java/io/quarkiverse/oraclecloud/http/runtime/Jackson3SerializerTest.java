package io.quarkiverse.oraclecloud.http.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Date;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.oracle.bmc.http.client.Serializer;
import com.oracle.bmc.objectstorage.model.Bucket;
import com.oracle.bmc.objectstorage.model.CreatePreauthenticatedRequestDetails;
import com.oracle.bmc.objectstorage.model.UpdateBucketDetails;
import com.oracle.bmc.serialization.jackson.JacksonSerializer;

/**
 * Compares the output with the serializer in the Jersey module of the SDK, which is on the class path only for this test.
 */
class Jackson3SerializerTest {

    private final Serializer sdk = JacksonSerializer.getDefaultSerializer();
    private final Serializer serializer = Jackson3Serializer.INSTANCE;

    @Test
    void writesTheSameJsonAsTheSdk() throws IOException {
        UpdateBucketDetails clearsMetadata = UpdateBucketDetails.builder().name("photos").metadata(null).build();
        CreatePreauthenticatedRequestDetails withDateAndEnum = CreatePreauthenticatedRequestDetails.builder().name("share")
                .accessType(CreatePreauthenticatedRequestDetails.AccessType.ObjectRead)
                .timeExpires(new Date(1_800_000_000_120L))
                .build();

        assertThat(serializer.writeValueAsString(clearsMetadata)).isEqualTo(sdk.writeValueAsString(clearsMetadata))
                .contains("\"metadata\":null").doesNotContain("compartmentId");
        assertThat(serializer.writeValueAsString(withDateAndEnum)).isEqualTo(sdk.writeValueAsString(withDateAndEnum))
                .contains("2027-01-15T08:00:00.120Z");
        assertThat(serializer.writeValueAsString(Map.of("key", "value"))).isEqualTo("{\"key\":\"value\"}");
    }

    @Test
    void readsTheSameModelAsTheSdk() throws IOException {
        String json = """
                {"name":"photos","timeCreated":"2026-12-28T10:15:30.123456Z","storageTier":"Standard",
                "freeformTags":{"team":"a"},"addedLater":{"x":1}}""";

        Bucket bucket = serializer.readValue(json, Bucket.class);

        assertThat(bucket).isEqualTo(sdk.readValue(json, Bucket.class));
        assertThat(bucket.getStorageTier()).isEqualTo(Bucket.StorageTier.Standard);
    }
}
