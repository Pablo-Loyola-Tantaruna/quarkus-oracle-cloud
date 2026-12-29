package io.quarkiverse.oraclecloud.http.runtime;

import java.io.IOException;
import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import com.oracle.bmc.http.client.Serializer;
import com.oracle.bmc.http.client.internal.ExplicitlySetBmcModel;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.annotation.JsonPOJOBuilder.Value;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.cfg.MapperConfig;
import tools.jackson.databind.introspect.AnnotatedClass;
import tools.jackson.databind.introspect.JacksonAnnotationIntrospector;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.PropertyWriter;
import tools.jackson.databind.ser.std.SimpleBeanPropertyFilter;
import tools.jackson.databind.ser.std.SimpleFilterProvider;

/**
 * Reads and writes the models of the SDK as the Jackson 2 serializer in its Jersey modules does. Without
 * {@code DETECT_PARAMETER_NAMES} Jackson 3 also ignores {@code @ConstructorProperties}, which some models need.
 */
final class Jackson3Serializer implements Serializer {

    static final Jackson3Serializer INSTANCE = new Jackson3Serializer();

    private final JsonMapper mapper = JsonMapper.builderWithJackson2Defaults()
            .enable(MapperFeature.DETECT_PARAMETER_NAMES)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DateTimeFeature.WRITE_UTC_AS_OFFSET)
            .annotationIntrospector(new SdkAnnotationIntrospector())
            .filterProvider(new SimpleFilterProvider().addFilter(ExplicitlySetBmcModel.EXPLICITLY_SET_FILTER_NAME,
                    new ExplicitlySetFilter()))
            .build();

    private Jackson3Serializer() {
    }

    @Override
    public <T> T readValue(String json, Class<T> type) throws IOException {
        try {
            return mapper.readValue(json, type);
        } catch (JacksonException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    @Override
    public <T> T readValue(byte[] json, Class<T> type) throws IOException {
        try {
            return mapper.readValue(json, type);
        } catch (JacksonException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    <T> List<T> readList(byte[] json, Class<T> type) throws IOException {
        try {
            return mapper.readValue(json, mapper.getTypeFactory().constructCollectionType(List.class, type));
        } catch (JacksonException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    @Override
    public String writeValueAsString(Object value) throws IOException {
        try {
            return mapper.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    /**
     * Leaves out the properties that are null, unless the caller set them to null on purpose, for example to clear a value
     * in an update.
     */
    private static final class ExplicitlySetFilter extends SimpleBeanPropertyFilter {

        @Override
        public void serializeAsProperty(Object model, JsonGenerator generator, SerializationContext context,
                PropertyWriter writer)
                throws Exception {
            if (isSet(model, writer)) {
                writer.serializeAsProperty(model, generator, context);
            } else if (!generator.canOmitProperties()) {
                writer.serializeAsOmittedProperty(model, generator, context);
            }
        }

        private static boolean isSet(Object model, PropertyWriter writer) throws Exception {
            String name = writer.getName();
            if (ExplicitlySetBmcModel.EXPLICITLY_SET_PROPERTY_NAME.equals(name)) {
                return false;
            }
            return !(writer instanceof BeanPropertyWriter property) || property.get(model) != null
                    || (model instanceof ExplicitlySetBmcModel explicit && explicit.wasPropertyExplicitlySet(name));
        }
    }

    /**
     * Finds the builders of the models, which the SDK declares with the annotations of Jackson 2. Jackson 3 ignores those.
     */
    private static final class SdkAnnotationIntrospector extends JacksonAnnotationIntrospector {

        @Override
        public Class<?> findPOJOBuilder(MapperConfig<?> config, AnnotatedClass type) {
            JsonDeserialize annotation = type.getRawType().getAnnotation(JsonDeserialize.class);
            return annotation == null || annotation.builder() == Void.class ? super.findPOJOBuilder(config, type)
                    : annotation.builder();
        }

        @Override
        public Value findPOJOBuilderConfig(MapperConfig<?> config, AnnotatedClass type) {
            JsonPOJOBuilder annotation = type.getRawType().getAnnotation(JsonPOJOBuilder.class);
            return annotation == null ? super.findPOJOBuilderConfig(config, type)
                    : new Value(annotation.buildMethodName(), annotation.withPrefix());
        }
    }
}
