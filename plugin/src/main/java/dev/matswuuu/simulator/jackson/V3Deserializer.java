package dev.matswuuu.simulator.jackson;

import ru.cristalix.core.math.V3;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Reads a {@link V3} from a config value.
 * <p>
 * The vector has no default constructor, so Jackson cannot build one on its own. Both shapes the
 * rest of the config uses are accepted: an object with the coordinates as its properties and an
 * array with the coordinates in the order x, y, z. The z coordinate is optional and defaults to
 * zero, the x and y coordinates are not.
 */
public class V3Deserializer extends ValueDeserializer<V3> {

    @Override
    public Class<?> handledType() {
        return V3.class;
    }

    @Override
    public V3 deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
        JsonToken token = parser.currentToken();
        if (token == null) {
            token = parser.nextToken();
        }

        if (token == JsonToken.START_ARRAY) {
            return deserializeArray(parser, context);
        }
        if (token == JsonToken.START_OBJECT) {
            return deserializeObject(parser, context);
        }
        if (token == JsonToken.VALUE_NULL) {
            return null;
        }

        return (V3) context.handleUnexpectedToken(V3.class, parser);
    }

    private V3 deserializeArray(JsonParser parser, DeserializationContext context) throws JacksonException {
        if (parser.nextToken() == JsonToken.END_ARRAY) {
            return context.reportInputMismatch(V3.class, "V3 array must contain at least 2 values");
        }
        Double x = readCoordinate(parser, context, "x");

        if (parser.nextToken() == JsonToken.END_ARRAY) {
            return context.reportInputMismatch(V3.class, "V3 array must contain at least 2 values");
        }
        Double y = readCoordinate(parser, context, "y");

        // z (optional)
        Double z = null;
        if (parser.nextToken() != JsonToken.END_ARRAY) {
            z = readCoordinate(parser, context, "z");

            if (parser.nextToken() != JsonToken.END_ARRAY) {
                return context.reportInputMismatch(V3.class, "V3 array must contain 2 or 3 values");
            }
        }

        return new V3(require(context, x, "x"), require(context, y, "y"), z == null ? 0.0 : z);
    }

    private V3 deserializeObject(JsonParser parser, DeserializationContext context) throws JacksonException {
        Coordinates coordinates = new Coordinates();

        JsonToken token;
        while ((token = parser.nextToken()) != JsonToken.END_OBJECT) {
            if (token == null) {
                return context.reportInputMismatch(V3.class, "Unexpected end of V3 object");
            }
            if (token != JsonToken.PROPERTY_NAME) {
                context.reportWrongTokenException(V3.class, JsonToken.PROPERTY_NAME,
                        "Expected V3 property name");
                parser.skipChildren();
                continue;
            }

            String propertyName = parser.currentName();
            parser.nextToken();

            switch (propertyName) {
                case "x" -> coordinates.x = readCoordinate(parser, context, "x");
                case "y" -> coordinates.y = readCoordinate(parser, context, "y");
                case "z" -> coordinates.z = readCoordinate(parser, context, "z");
                default -> handleUnknownProperty(parser, context, coordinates, propertyName);
            }
        }

        if (coordinates.x == null) {
            return context.reportInputMismatch(V3.class, "V3 object must have an x coordinate");
        }
        if (coordinates.y == null) {
            return context.reportInputMismatch(V3.class, "V3 object must have a y coordinate");
        }
        return new V3(coordinates.x, coordinates.y, coordinates.z == null ? 0.0 : coordinates.z);
    }

    private void handleUnknownProperty(JsonParser parser, DeserializationContext context,
                                       Coordinates coordinates, String propertyName) throws JacksonException {
        if (!context.handleUnknownProperty(parser, this, coordinates, propertyName)) {
            parser.skipChildren();
        }
    }

    private Double readCoordinate(JsonParser parser, DeserializationContext context, String name) throws JacksonException {
        JsonToken token = parser.currentToken();
        if (token == JsonToken.VALUE_NULL) {
            return null;
        }
        if (token != null && token.isNumeric()) {
            return parser.getDoubleValue();
        }
        if (token == JsonToken.VALUE_STRING) {
            String value = parser.getString().trim();
            if (value.isEmpty()) {
                return null;
            }
            try {
                return Double.valueOf(value);
            } catch (NumberFormatException ignored) {
                context.reportInputMismatch(V3.class, "V3 coordinate '%s' must be a number", name);
            }
        }

        return (Double) context.handleUnexpectedToken(Double.class, parser);
    }

    private double require(DeserializationContext context, Double coordinate, String name) throws JacksonException {
        if (coordinate == null) {
            return context.reportInputMismatch(V3.class, "V3 coordinate '%s' must be a number", name);
        }
        return coordinate;
    }

    /**
     * The values read so far. The vector itself is immutable, so the unknown property handler is
     * given these instead.
     */
    private static final class Coordinates {

        private Double x;
        private Double y;
        private Double z;

    }

}
