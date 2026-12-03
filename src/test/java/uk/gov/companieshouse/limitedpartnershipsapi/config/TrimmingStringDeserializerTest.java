package uk.gov.companieshouse.limitedpartnershipsapi.config;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TrimmingStringDeserializerTest {

    private record Wrapper(String value) {}

    // ACCEPT_EMPTY_ARRAY_AS_NULL_OBJECT makes StringDeserializer return null for [], which is one of the
    // cases where the deserializer itself (rather than Jackson's null handling) produces a null value
    private final JsonMapper jsonMapper = JsonMapper.builder()
            .addModule(new SimpleModule().addDeserializer(String.class, new TrimmingStringDeserializer()))
            .enable(DeserializationFeature.ACCEPT_EMPTY_ARRAY_AS_NULL_OBJECT)
            .build();

    @Test
    void shouldTrimNonNullValue() {
        Wrapper wrapper = jsonMapper.readValue("{\"value\": \" \\t test value \\n\"}", Wrapper.class);

        assertEquals("test value", wrapper.value());
    }

    @Test
    void shouldReturnNullWhenStringDeserializerReturnsNull() {
        Wrapper wrapper = jsonMapper.readValue("{\"value\": []}", Wrapper.class);

        assertNull(wrapper.value());
    }

    @Test
    void shouldReturnNullForJsonNull() {
        Wrapper wrapper = jsonMapper.readValue("{\"value\": null}", Wrapper.class);

        assertNull(wrapper.value());
    }
}
