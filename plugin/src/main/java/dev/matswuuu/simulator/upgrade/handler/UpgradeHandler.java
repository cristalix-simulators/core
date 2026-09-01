package dev.matswuuu.simulator.upgrade.handler;

import dev.matswuuu.simulator.requriement.Description;
import dev.matswuuu.simulator.upgrade.UpgradeContext;
import dev.matswuuu.simulator.upgrade.config.Upgrade;
import dev.matswuuu.simulator.util.GenericUtils;

public interface UpgradeHandler<C extends UpgradeContext, U extends Upgrade> {

    default boolean supports(UpgradeContext context, Upgrade upgrade) {
        return GenericUtils.matchByGenericInterface(getClass(), context, upgrade);
    }

    void upgrade(C context, U upgrade);

    default Description getDescription(C context, U previousUpgrade, U nextUpgrade) {
        return Description.builder().build();
    }

}
