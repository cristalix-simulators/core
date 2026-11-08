package dev.matswuuu.simulator.element.healthbar;

import dev.xdark.clientapi.entity.EntityLivingBase;
import dev.xdark.clientapi.potion.PotionEffect;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Collection;

@Getter
@RequiredArgsConstructor
public enum HealthBarSkin {

    DEFAULT("\ue19a", Palette.RED, Palette.RED_LIGHT),
    POISON("\ue19e", new Color(18, 130, 17, 1.0), new Color(25, 176, 23, 1.0)),
    WITHER("\ue19f", new Color(48, 48, 48, 1.0), new Color(74, 74, 74, 1.0)),
    ABSORPTION("\ue19c", new Color(242, 141, 0, 1.0), new Color(255, 166, 41, 1.0));

    private static final int REGENERATION_ID = 10;
    private static final int POISON_ID = 19;
    private static final int WITHER_ID = 20;
    private static final int ABSORPTION_ID = 22;

    private final String icon;
    private final Color color;
    private final Color outlineColor;

    public static HealthBarSkin of(EntityLivingBase entity) {
        Collection<PotionEffect> effects = entity.getActivePotionEffects();
        if (effects == null || effects.isEmpty()) return DEFAULT;

        boolean poison = false;
        boolean wither = false;
        boolean absorption = false;
        for (PotionEffect effect : effects) {
            int id = effect.getPotion().getId();
            if (id == POISON_ID) {
                poison = true;
            } else if (id == WITHER_ID) {
                wither = true;
            } else if (id == ABSORPTION_ID) {
                absorption = true;
            }
        }

        if (poison) return POISON;
        if (wither) return WITHER;
        if (absorption && entity.getAbsorptionAmount() > 0) return ABSORPTION;
        return DEFAULT;
    }

    public static boolean hasRegeneration(EntityLivingBase entity) {
        Collection<PotionEffect> effects = entity.getActivePotionEffects();
        if (effects == null || effects.isEmpty()) return false;

        for (PotionEffect effect : effects) {
            if (effect.getPotion().getId() == REGENERATION_ID) {
                return true;
            }
        }
        return false;
    }

}
