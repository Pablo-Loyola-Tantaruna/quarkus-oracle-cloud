package io.quarkiverse.oraclecloud.queue.runtime;

import java.net.URI;
import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "quarkus.oracle-cloud.queue")
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
public interface QueueConfig {

    /**
     * The URL to send the requests that manage queues to, instead of the one of the region.
     */
    Optional<URI> endpointOverride();

    /**
     * The messages endpoint of the queue, which OCI shows in the details of the queue. It is required to inject
     * `QueueClient`, because it is different from the URL of the region.
     */
    Optional<URI> messagesEndpoint();
}
