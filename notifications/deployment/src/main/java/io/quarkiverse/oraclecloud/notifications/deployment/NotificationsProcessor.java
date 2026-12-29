package io.quarkiverse.oraclecloud.notifications.deployment;

import io.quarkiverse.oraclecloud.common.deployment.OracleCloudClientBuildItem;
import io.quarkiverse.oraclecloud.notifications.runtime.NotificationsProducer;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.BuildSteps;
import io.quarkus.deployment.builditem.FeatureBuildItem;

@BuildSteps(onlyIf = NotificationsEnabled.class)
class NotificationsProcessor {

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem("oracle-cloud-notifications");
    }

    @BuildStep
    AdditionalBeanBuildItem producer() {
        return new AdditionalBeanBuildItem(NotificationsProducer.class);
    }

    @BuildStep
    OracleCloudClientBuildItem clients() {
        return new OracleCloudClientBuildItem(NotificationsProducer.class,
                "quarkus.oracle-cloud.notifications.endpoint-override");
    }
}
