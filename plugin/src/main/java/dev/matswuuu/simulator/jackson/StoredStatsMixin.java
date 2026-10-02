package dev.matswuuu.simulator.jackson;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import dev.matswuuu.simulator.stat.Stat;

import java.util.Collection;
import java.util.Set;

/**
 * Makes an {@code Aura} or a {@code Pet} serialize and deserialize {@code stats} through its backing
 * field instead of through {@code getStats()}.
 *
 * <p>Those two are not the same thing. {@code getStats()} returns the view with the awakening bonus
 * applied - that is what gameplay must read, so it stays as it is - while the field holds the value
 * the bonus is applied to. Jackson prefers a getter over its field, so without this the server would
 * send bonus-applied values, the client would store them as its own base and apply the bonus again
 * when it drew the tooltip, and the player would see the bonus squared. Sending the stored value puts
 * the single application on whichever side reads it, which is also exactly what the persistence layer
 * stores, so a save and a page load cannot disagree about what the base value is.
 *
 * <p>{@code @JsonIgnore} on the getter plus an explicit {@code @JsonProperty} on the field is
 * Jackson's split-property form: the property survives, but only the field takes part in it. The
 * client is unaffected either way - it deserializes with Gson, which reads fields and ignores Jackson
 * annotations - so this only has to hold for the server's mapper.
 *
 * @see BackingFieldSerializerModifier
 */
public abstract class StoredStatsMixin {

    @JsonIgnore
    public abstract Collection<Stat> getStats();

    @JsonProperty("stats")
    private Set<Stat> stats;

}