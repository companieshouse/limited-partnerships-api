package uk.gov.companieshouse.limitedpartnershipsapi.config;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.std.DelegatingDeserializer;
import tools.jackson.databind.util.TokenBuffer;

/**
 * Wraps Jackson's own enum deserializer (held in the inherited {@code _delegatee} field) so that
 * enum values are trimmed before Jackson converts them into an enum constant.
 */
public class TrimmingEnumDeserializer extends DelegatingDeserializer {

    /**
     * @param delegatee the deserializer Jackson would normally use for this enum type. It is stored by
     *                  {@link DelegatingDeserializer} in the protected {@code _delegatee} field and does
     *                  the actual conversion from string to enum constant (including calling any
     *                  {@code @JsonCreator} method).
     */
    public TrimmingEnumDeserializer(ValueDeserializer<?> delegatee) {
        super(delegatee);
    }

    /**
     * Called by Jackson when it creates a more specific version of the wrapped Jackson enum deserializer
     * (e.g. for a particular property), so that the new version is wrapped too.
     */
    @Override
    protected ValueDeserializer<?> newDelegatingInstance(ValueDeserializer<?> newDelegatee) {
        return new TrimmingEnumDeserializer(newDelegatee);
    }

    /**
     * Trims the incoming string before passing it to Jackson's enum deserializer.
     * <p>
     * This is needed because enums with a {@code @JsonCreator(String)} method are given the raw JSON
     * text directly, so {@link TrimmingStringDeserializer} never sees these values.
     */
    @Override
    public Object deserialize(JsonParser jsonParser, DeserializationContext context) {
        // Only string values can need trimming; numbers, nulls etc. go straight to the wrapped deserializer
        if (jsonParser.hasToken(JsonToken.VALUE_STRING)) {
            String text = jsonParser.getString();
            String trimmed = text.strip();

            // Only do the extra work when there is whitespace to remove
            if (!trimmed.equals(text)) {
                // The parser's current value can't be changed, so write the trimmed value into a buffer
                // and give Jackson's enum deserializer (_delegatee) a new parser that reads from that buffer instead
                try (TokenBuffer buffer = context.bufferForInputBuffering(jsonParser)) {
                    buffer.writeString(trimmed);
                    try (JsonParser trimmedParser = buffer.asParserOnFirstToken(context)) {
                        return _delegatee.deserialize(trimmedParser, context);
                    }
                }
            }
        }
        // Not a string, or nothing to trim, so let Jackson's enum deserializer (_delegatee) read the value as normal
        return _delegatee.deserialize(jsonParser, context);
    }
}
