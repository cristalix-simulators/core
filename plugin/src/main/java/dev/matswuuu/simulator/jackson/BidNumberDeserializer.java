package dev.matswuuu.simulator.jackson;

import dev.matswuuu.simulator.number.BigNumber;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.*;

public class BidNumberDeserializer extends ValueDeserializer<BigNumber> {

    @Override
    public BigNumber deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
        switch (p.currentToken()) {
            case VALUE_NUMBER_INT, VALUE_NUMBER_FLOAT -> {
                return new BigNumber(p.getDoubleValue());
            }
            case START_OBJECT ->  {
                JsonNode node = p.readValueAsTree();
                double mantissa = node.get("mantissa").asDouble();
                long exponent = node.get("exponent").asLong();
                return new BigNumber(mantissa, exponent);
            }
            case null, default -> {
                return ctxt.reportInputMismatch(BigNumber.class, "Unexpected input");
            }
        }
    }

}
