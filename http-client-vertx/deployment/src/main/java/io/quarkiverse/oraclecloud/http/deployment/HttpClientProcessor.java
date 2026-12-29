package io.quarkiverse.oraclecloud.http.deployment;

import com.oracle.bmc.http.client.HttpProvider;

import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.ExtensionSslNativeSupportBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ServiceProviderBuildItem;

class HttpClientProcessor {

    private static final String FEATURE = "oracle-cloud-http-client-vertx";

    @BuildStep
    ServiceProviderBuildItem httpProvider() {
        return ServiceProviderBuildItem.allProvidersFromClassPath(HttpProvider.class.getName());
    }

    @BuildStep
    ExtensionSslNativeSupportBuildItem ssl() {
        return new ExtensionSslNativeSupportBuildItem(FEATURE);
    }
}
