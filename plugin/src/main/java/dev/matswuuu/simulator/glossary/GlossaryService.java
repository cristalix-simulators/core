package dev.matswuuu.simulator.glossary;

import lombok.Getter;

import java.util.*;

public class GlossaryService {

    private final Set<GlossaryDetailsProvider> providers = new LinkedHashSet<>();
    @Getter
    private final Map<String, GlossaryCategory> categories = new LinkedHashMap<>();

    public GlossaryService() {

    }

    public void registerDetailsProvider(GlossaryDetailsProvider provider) {
        providers.add(provider);
    }

    public void addCategory(GlossaryCategory category) {
        categories.put(category.id(), category);
    }

    public Optional<GlossaryObjectDetails> getDetails(String name) {
        return providers.stream()
                .map(provider -> provider.getDetails().get(name))
                .filter(Objects::nonNull)
                .findFirst();
    }

}