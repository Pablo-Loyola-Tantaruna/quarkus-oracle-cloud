package io.quarkiverse.oraclecloud.objectstorage.deployment;

import io.quarkiverse.oraclecloud.common.deployment.OracleCloudClientBuildItem;
import io.quarkiverse.oraclecloud.objectstorage.runtime.ObjectStorageProducer;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.BuildSteps;
import io.quarkus.deployment.builditem.FeatureBuildItem;

@BuildSteps(onlyIf = ObjectStorageEnabled.class)
class ObjectStorageProcessor {

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem("oracle-cloud-object-storage");
    }

    @BuildStep
    AdditionalBeanBuildItem producer() {
        return new AdditionalBeanBuildItem(ObjectStorageProducer.class);
    }

    @BuildStep
    OracleCloudClientBuildItem client() {
        return new OracleCloudClientBuildItem(ObjectStorageProducer.class,
                "quarkus.oracle-cloud.object-storage.endpoint-override");
    }
}
