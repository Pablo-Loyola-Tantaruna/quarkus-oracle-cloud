package io.quarkiverse.oraclecloud.common.deployment;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.jboss.jandex.DotName;

import io.quarkiverse.oraclecloud.common.runtime.AuthenticationProducer;
import io.quarkiverse.oraclecloud.common.runtime.HttpProviderProducer;
import io.quarkiverse.oraclecloud.common.runtime.OracleCloudClientFactory;
import io.quarkiverse.oraclecloud.common.runtime.OracleCloudClientRecorder;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.arc.deployment.BeanContainerBuildItem;
import io.quarkus.arc.deployment.SyntheticBeansRuntimeInitBuildItem;
import io.quarkus.arc.deployment.ValidationPhaseBuildItem;
import io.quarkus.arc.processor.BeanInfo;
import io.quarkus.arc.processor.InjectionPointInfo;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.Consume;
import io.quarkus.deployment.annotations.ExecutionTime;
import io.quarkus.deployment.annotations.Record;
import io.quarkus.deployment.builditem.ServiceStartBuildItem;

class OracleCloudProcessor {

    @BuildStep
    AdditionalBeanBuildItem producers() {
        return new AdditionalBeanBuildItem(AuthenticationProducer.class, HttpProviderProducer.class,
                OracleCloudClientFactory.class);
    }

    /**
     * An application with a missing setting does not start. A client that nothing injects, or that the application replaced
     * with its own bean, needs no settings, and one behind an {@code Instance} is created when it is asked for.
     */
    @BuildStep
    @Record(ExecutionTime.RUNTIME_INIT)
    @Consume(BeanContainerBuildItem.class)
    @Consume(SyntheticBeansRuntimeInitBuildItem.class)
    void createInjectedClients(OracleCloudClientRecorder recorder, List<OracleCloudClientBuildItem> clients,
            ValidationPhaseBuildItem validation, BuildProducer<ServiceStartBuildItem> started) {
        Set<DotName> producers = clients.stream().map(OracleCloudClientBuildItem::getProducer).collect(Collectors.toSet());
        validation.getContext().getInjectionPoints().stream()
                .map(InjectionPointInfo::getResolvedBean)
                .filter(Objects::nonNull)
                .filter(bean -> bean.isProducerMethod() && producers.contains(bean.getDeclaringBean().getBeanClass()))
                .map(BeanInfo::getIdentifier)
                .distinct()
                .sorted()
                .forEach(recorder::create);
        started.produce(new ServiceStartBuildItem("oracle-cloud"));
    }
}
