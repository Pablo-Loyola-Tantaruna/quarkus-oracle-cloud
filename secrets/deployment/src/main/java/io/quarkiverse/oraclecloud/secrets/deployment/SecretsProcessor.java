package io.quarkiverse.oraclecloud.secrets.deployment;

import io.quarkiverse.oraclecloud.common.deployment.OracleCloudClientBuildItem;
import io.quarkiverse.oraclecloud.secrets.runtime.SecretsCredentialsProvider;
import io.quarkiverse.oraclecloud.secrets.runtime.SecretsProducer;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.BuildSteps;
import io.quarkus.deployment.builditem.FeatureBuildItem;

@BuildSteps(onlyIf = SecretsEnabled.class)
class SecretsProcessor {

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem("oracle-cloud-secrets");
    }

    @BuildStep
    AdditionalBeanBuildItem producer() {
        return new AdditionalBeanBuildItem(SecretsProducer.class);
    }

    /**
     * Datasources look the provider up by its name when the application runs, which ArC cannot see.
     */
    @BuildStep
    AdditionalBeanBuildItem credentialsProvider() {
        return AdditionalBeanBuildItem.unremovableOf(SecretsCredentialsProvider.class);
    }

    @BuildStep
    OracleCloudClientBuildItem client() {
        return new OracleCloudClientBuildItem(SecretsProducer.class, "quarkus.oracle-cloud.secrets.endpoint-override");
    }
}
