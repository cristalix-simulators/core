package dev.matswuuu.simulator.glossary;

import java.util.*;

public class GlossaryService {

    private final Set<GlossaryDetailsProvider> providers = new HashSet<>();

    public void registerDetailsProvider(GlossaryDetailsProvider provider) {
        providers.add(provider);
    }

    public Optional<GlossaryObjectDetails> getDetails(String name) {
        return providers.stream()
                .map(provider -> provider.getDetails().get(name))
                .filter(Objects::nonNull)
                .findFirst();
    }

}