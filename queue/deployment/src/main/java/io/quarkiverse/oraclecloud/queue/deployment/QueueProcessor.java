package io.quarkiverse.oraclecloud.queue.deployment;

import io.quarkiverse.oraclecloud.common.deployment.OracleCloudClientBuildItem;
import io.quarkiverse.oraclecloud.queue.runtime.QueueProducer;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.BuildSteps;
import io.quarkus.deployment.builditem.FeatureBuildItem;

@BuildSteps(onlyIf = QueueEnabled.class)
class QueueProcessor {

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem("oracle-cloud-queue");
    }

    @BuildStep
    AdditionalBeanBuildItem producer() {
        return new AdditionalBeanBuildItem(QueueProducer.class);
    }

    @BuildStep
    void clients(BuildProducer<OracleCloudClientBuildItem> clients) {
        clients.produce(new OracleCloudClientBuildItem(QueueProducer.class, "quarkus.oracle-cloud.queue.endpoint-override"));
        clients.produce(new OracleCloudClientBuildItem(QueueProducer.class, "quarkus.oracle-cloud.queue.messages-endpoint"));
    }
}
