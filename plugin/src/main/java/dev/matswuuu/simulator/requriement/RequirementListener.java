package dev.matswuuu.simulator.requriement;

import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.util.GenericUtils;

import java.util.Map;

public interface RequirementListener<C extends RequirementTarget> {

    default boolean supports(RequirementTarget target) {
        return GenericUtils.matchByGenericInterface(getClass(), target);
    }

    void onCompleted(C target, Class<? extends Requirement> targetRequirement, Context context);

    record Context(Map<String, Object> data) {

        @SuppressWarnings("unchecked")
        public <T> T getData(String key) {
            Object o = data.get(key);
            return o == null ? null : (T) o;
        }

    }

}
