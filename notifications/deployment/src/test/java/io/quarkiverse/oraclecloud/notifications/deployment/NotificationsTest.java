package io.quarkiverse.oraclecloud.notifications.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.ons.NotificationControlPlaneClient;
import com.oracle.bmc.ons.NotificationDataPlaneClient;
import com.oracle.bmc.ons.model.CreateTopicDetails;
import com.oracle.bmc.ons.model.MessageDetails;
import com.oracle.bmc.ons.requests.CreateTopicRequest;
import com.oracle.bmc.ons.requests.PublishMessageRequest;

import io.quarkus.test.QuarkusExtensionTest;

class NotificationsTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.oracle-cloud.devservices.memory-limit", "768M");

    @Inject
    NotificationControlPlaneClient topics;

    @Inject
    NotificationDataPlaneClient client;

    @ConfigProperty(name = "quarkus.oracle-cloud.auth.api-key.tenant-id")
    String compartment;

    @Test
    void publishesToATopic() {
        String topic = topics.createTopic(CreateTopicRequest.builder()
                .createTopicDetails(CreateTopicDetails.builder().name("orders").compartmentId(compartment).build())
                .build()).getNotificationTopic().getTopicId();

        assertThat(publish(topic)).isNotBlank();
        assertThatExceptionOfType(BmcException.class).isThrownBy(() -> publish("ocid1.onstopic.oc1..unknown"))
                .satisfies(e -> assertThat(e.getStatusCode()).isEqualTo(404));
    }

    private String publish(String topic) {
        return client.publishMessage(PublishMessageRequest.builder().topicId(topic)
                .messageDetails(MessageDetails.builder().title("Order").body("Olá").build())
                .build()).getPublishResult().getMessageId();
    }
}
