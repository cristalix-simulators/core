package dev.matswuuu.simulator.jackson;

import dev.matswuuu.simulator.number.BigNumber;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

public class BidNumberSerializer extends ValueSerializer<BigNumber> {

    @Override
    public Class<?> handledType() {
        return BigNumber.class;
    }

    @Override
    public void serialize(BigNumber value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
        gen.writeStartObject();
        gen.writeNumberProperty("mantissa", value.getMantissa());
        gen.writeNumberProperty("exponent", value.getExponent());
        gen.writeEndObject();
    }

}
