package io.quarkiverse.oraclecloud.common.runtime;

import io.quarkus.arc.Arc;
import io.quarkus.arc.ArcContainer;
import io.quarkus.runtime.annotations.Recorder;

@Recorder
public class OracleCloudClientRecorder {

    public void create(String beanIdentifier) {
        ArcContainer container = Arc.container();
        container.instance(container.bean(beanIdentifier)).get();
    }
}
