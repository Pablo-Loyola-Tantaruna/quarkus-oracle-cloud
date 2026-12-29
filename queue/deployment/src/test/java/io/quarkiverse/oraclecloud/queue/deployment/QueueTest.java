package io.quarkiverse.oraclecloud.queue.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.queue.QueueAdminClient;
import com.oracle.bmc.queue.QueueClient;
import com.oracle.bmc.queue.model.CreateQueueDetails;
import com.oracle.bmc.queue.model.GetMessage;
import com.oracle.bmc.queue.model.PutMessagesDetails;
import com.oracle.bmc.queue.model.PutMessagesDetailsEntry;
import com.oracle.bmc.queue.requests.CreateQueueRequest;
import com.oracle.bmc.queue.requests.DeleteMessageRequest;
import com.oracle.bmc.queue.requests.GetMessagesRequest;
import com.oracle.bmc.queue.requests.GetWorkRequestRequest;
import com.oracle.bmc.queue.requests.PutMessagesRequest;

import io.quarkus.test.QuarkusExtensionTest;

class QueueTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.oracle-cloud.devservices.memory-limit", "768M");

    @Inject
    QueueAdminClient admin;

    @Inject
    QueueClient client;

    @ConfigProperty(name = "quarkus.oracle-cloud.auth.api-key.tenant-id")
    String compartment;

    @Test
    void sendsReceivesAndDeletesAMessage() {
        String queue = createQueue();

        client.putMessages(PutMessagesRequest.builder().queueId(queue)
                .putMessagesDetails(PutMessagesDetails.builder()
                        .messages(List.of(PutMessagesDetailsEntry.builder().content("olá").build())).build())
                .build());

        List<GetMessage> received = receive(queue, 0);
        assertThat(received).extracting(GetMessage::getContent).containsExactly("olá");

        client.deleteMessage(DeleteMessageRequest.builder().queueId(queue)
                .messageReceipt(receive(queue, 30).get(0).getReceipt()).build());
        assertThat(receive(queue, 0)).isEmpty();
    }

    private String createQueue() {
        String work = admin.createQueue(CreateQueueRequest.builder()
                .createQueueDetails(CreateQueueDetails.builder().compartmentId(compartment).displayName("orders").build())
                .build()).getOpcWorkRequestId();
        return admin.getWorkRequest(GetWorkRequestRequest.builder().workRequestId(work).build())
                .getWorkRequest().getResources().get(0).getIdentifier();
    }

    private List<GetMessage> receive(String queue, int visibilityInSeconds) {
        return client.getMessages(GetMessagesRequest.builder().queueId(queue)
                .visibilityInSeconds(visibilityInSeconds).timeoutInSeconds(0).build()).getGetMessages().getMessages();
    }
}
