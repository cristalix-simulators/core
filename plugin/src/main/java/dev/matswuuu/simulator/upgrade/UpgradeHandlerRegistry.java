package dev.matswuuu.simulator.upgrade;

import dev.matswuuu.simulator.requriement.Description;
import dev.matswuuu.simulator.upgrade.config.Upgrade;
import dev.matswuuu.simulator.upgrade.handler.UpgradeHandler;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

public class UpgradeHandlerRegistry {

    private final Set<UpgradeHandler<?, ?>> handlers = new HashSet<>();

    public UpgradeHandlerRegistry() {

    }

    public void registerHandler(UpgradeHandler<?, ?> handler) {
        handlers.add(handler);
    }

    @SuppressWarnings("unchecked")
    public <C extends UpgradeContext, U extends Upgrade> UpgradeHandler<C, U> findHandler(C context, U upgrade) {
        return handlers.stream()
                .filter(handler -> handler.supports(context, upgrade))
                .findFirst()
                .map(handler -> (UpgradeHandler<C, U>) handler)
                .orElseThrow(() -> new IllegalStateException(
                        "No UpgradeHandler was found for %s and %s"
                                .formatted(context.getClass(), upgrade.getClass())
                ));
    }

    public void upgrade(HasUpgrades hasUpgrades, UpgradeContext context) {
        for (Upgrade upgrade : hasUpgrades.getUpgrades()) {
            findHandler(context, upgrade).upgrade(context, upgrade);
        }
    }

    public Description getDescription(UpgradeContext context,
                                      @Nullable Upgrade previousUpgrade,
                                      Upgrade nextUpgrade) {
        return findHandler(context, nextUpgrade).getDescription(context, previousUpgrade, nextUpgrade);
    }

}
