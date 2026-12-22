package com.tokorumahan.api.products.infrastructure;

import org.openapitools.jackson.nullable.JsonNullable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.BeanProperty;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * Dukungan Jackson 3 (Spring Boot 4.2) untuk tipe {@link JsonNullable} hasil OpenAPI Generator 3.1.
 * Memastikan field nullable terserialisasi sebagai nilai mentah/null dan membedakan field yang
 * tidak dikirim ({@code undefined}) vs dikirim eksplisit bernilai {@code null} pada PATCH.
 */
@Configuration
public class JsonNullableJacksonConfig {

    @Bean
    @SuppressWarnings({"rawtypes", "unchecked"})
    JacksonModule jsonNullableJacksonModule() {
        SimpleModule module = new SimpleModule("JsonNullableJackson3Module");
        module.addSerializer((Class) JsonNullable.class, new JsonNullableValueSerializer());
        module.addDeserializer((Class) JsonNullable.class, new JsonNullableValueDeserializer(null));
        return module;
    }

    private static final class JsonNullableValueSerializer extends ValueSerializer<JsonNullable<?>> {

        @Override
        public void serialize(JsonNullable<?> value, JsonGenerator gen, SerializationContext ctxt)
                throws JacksonException {
            if (value == null || !value.isPresent() || value.get() == null) {
                ctxt.defaultSerializeNullValue(gen);
                return;
            }
            ctxt.writeValue(gen, value.get());
        }

        @Override
        public boolean isEmpty(SerializationContext ctxt, JsonNullable<?> value) {
            return value == null || !value.isPresent();
        }
    }

    private static final class JsonNullableValueDeserializer extends ValueDeserializer<JsonNullable<?>> {

        private final JavaType valueType;

        private JsonNullableValueDeserializer(JavaType valueType) {
            this.valueType = valueType;
        }

        @Override
        public ValueDeserializer<?> createContextual(DeserializationContext ctxt, BeanProperty property) {
            JavaType wrapperType = property != null ? property.getType() : ctxt.getContextualType();
            JavaType innerType = (wrapperType != null && wrapperType.containedTypeCount() > 0)
                    ? wrapperType.containedType(0)
                    : ctxt.constructType(Object.class);
            return new JsonNullableValueDeserializer(innerType);
        }

        @Override
        public JsonNullable<?> deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
            if (p.currentToken() == JsonToken.VALUE_NULL) {
                return JsonNullable.of(null);
            }
            JavaType targetType = valueType != null ? valueType : ctxt.constructType(Object.class);
            Object inner = ctxt.readValue(p, targetType);
            return JsonNullable.of(inner);
        }

        @Override
        public Object getNullValue(DeserializationContext ctxt) {
            return JsonNullable.of(null);
        }

        @Override
        public Object getAbsentValue(DeserializationContext ctxt) {
            return JsonNullable.undefined();
        }
    }
}
