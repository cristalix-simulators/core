package dev.matswuuu.simulator.requriement;

import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.util.GenericUtils;

import java.util.Map;

public interface RequirementListener<C extends RequirementContext> {

    default boolean supports(RequirementContext context) {
        return GenericUtils.matchByGenericInterface(getClass(), context);
    }

    void onCompleted(C context, Class<? extends Requirement> targetRequirement, Context listenerContext);

    record Context(Map<String, Object> data) {

        @SuppressWarnings("unchecked")
        public <T> T getData(String key) {
            Object o = data.get(key);
            return o == null ? null : (T) o;
        }

    }

}
