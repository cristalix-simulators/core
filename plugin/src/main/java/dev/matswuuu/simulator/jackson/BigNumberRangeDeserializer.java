package dev.matswuuu.simulator.jackson;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.random.BigNumberRange;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;

/**
 * Reads a {@link BigNumberRange} either as {@code {min, max}} or as a single {@link BigNumber}, which
 * becomes a range holding just that value. A single value may be a plain number or the
 * {@code {mantissa, exponent}} object {@link BidNumberSerializer} writes, so a field that used to be a
 * {@link BigNumber} reads its old configs and documents unchanged.
 */
public class BigNumberRangeDeserializer extends ValueDeserializer<BigNumberRange> {

    @Override
    public BigNumberRange deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
        if (p.currentToken() != JsonToken.START_OBJECT) {
            BigNumber value = ctxt.readValue(p, BigNumber.class);
            return new BigNumberRange(value, value);
        }

        JsonNode node = p.readValueAsTree();
        if (!node.has("min") && !node.has("max")) {
            BigNumber value = ctxt.readTreeAsValue(node, BigNumber.class);
            return new BigNumberRange(value, value);
        }

        return new BigNumberRange(readBound(node, "min", ctxt), readBound(node, "max", ctxt));
    }

    /**
     * @return the bound, or zero if it is missing, as the bean deserialization used to leave it
     */
    private BigNumber readBound(JsonNode node, String name, DeserializationContext ctxt) {
        JsonNode bound = node.get(name);
        return bound == null || bound.isNull() ? BigNumber.ZERO : ctxt.readTreeAsValue(bound, BigNumber.class);
    }

}
