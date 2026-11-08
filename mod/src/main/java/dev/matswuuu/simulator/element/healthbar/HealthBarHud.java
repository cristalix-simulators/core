package dev.matswuuu.simulator.element.healthbar;

import dev.xdark.clientapi.entity.EntityPlayerSP;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.tick.PostTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.util.NumberFormatter;

import java.util.function.Function;

public class HealthBarHud extends Container {

    private static final double WIDTH = 364;
    private static final double HEIGHT = 24;
    private static final double CARVE_SIZE = 2;
    private static final double OUTLINE = 2;
    private static final double FILL_DURATION = 0.13;
    private static final double BOUNCE_DURATION = 0.13;
    private static final double SKIN_DURATION = 0.3;
    private static final Function<Double, Double> EASING = EasingFunc.EASE_OUT_CIRC;

    private final CarvedRectangle healthBar;
    private final CarvedRectangle healthFill;
    private final Text healthIcon;
    private final Text healthText;

    private float lastHealth = Float.NaN;
    private float lastMaxHealth = Float.NaN;
    private HealthBarSkin lastSkin;

    public HealthBarHud() {
        setSize(new V3(WIDTH, HEIGHT));

        healthFill = new CarvedRectangle(CARVE_SIZE)
                .setSize(new V3(0, HEIGHT))
                .setOriginAndAlign(Relative.LEFT)
                .setOutline(OUTLINE)
                .setColor(HealthBarSkin.DEFAULT.getColor())
                .setOutlineColor(HealthBarSkin.DEFAULT.getOutlineColor());
        healthIcon = createText(HealthBarSkin.DEFAULT.getIcon(), new V3(0, 0));
        healthText = createText(formatHealth(0, 0), new V3(16, 0));
        healthBar = new CarvedRectangle(CARVE_SIZE)
                .setSize(new V3(WIDTH, HEIGHT))
                .setOriginAndAlign(Relative.LEFT)
                .setOutline(OUTLINE)
                .setColor(Palette.BLACK_62)
                .setOutlineColor(Palette.GRAY_28)
                .addChild(healthFill, healthIcon, healthText);

        addChild(healthBar);

        registerEvent(PostTickEvent.class, event -> update());
    }

    private void update() {
        EntityPlayerSP player = Enginex.getPlayer();
        if (player == null || player.isSpectator() || player.isCreative()) {
            setEnabled(false);
            return;
        }

        if (!isEnabled()) {
            setEnabled(true);
        }

        float absorption = player.getAbsorptionAmount();
        float health = player.getHealth() + absorption;
        float maxHealth = player.getMaxHealth() + absorption;
        HealthBarSkin skin = HealthBarSkin.of(player);

        if (skin == lastSkin && health == lastHealth && maxHealth == lastMaxHealth) return;

        updateHealth(health, maxHealth, skin, HealthBarSkin.hasRegeneration(player));
        updateFill(health, maxHealth);

        lastHealth = health;
        lastMaxHealth = maxHealth;
        lastSkin = skin;
    }

    private void updateHealth(float health, float maxHealth, HealthBarSkin skin, boolean regeneration) {
        healthFill.setEnabled(health > 0);
        if (skin != lastSkin) {
            healthIcon.setValue(skin.getIcon());
            HealthBarSkin from = lastSkin != null ? lastSkin : skin;
            Animation.play(healthFill, "skin", SKIN_DURATION, EASING, (element, progress) -> {
                element.setColor(from.getColor().lerpRGB(skin.getColor(), progress));
                element.setOutlineColor(from.getOutlineColor().lerpRGB(skin.getOutlineColor(), progress));
            });
        }

        if (!Float.isNaN(lastHealth)) {
            if (regeneration) {
                playBounce(4, -6);
            } else if (health > lastHealth) {
                playBounce(8, -6);
            } else if (health < lastHealth) {
                playBounce(-8, 6);
            }
        }

        healthText.setValue(formatHealth(Math.round(health), Math.round(maxHealth)));
        healthIcon.setPos(new V3(-(healthText.getSizeX() / 2) - 4, 0));
        healthText.setPos(new V3(12, 0));
    }

    private void updateFill(float health, float maxHealth) {
        double ratio = maxHealth > 0 ? Math.min(health, maxHealth) / (double) maxHealth : 0;
        V3 from = healthFill.getSize();
        V3 to = new V3(WIDTH * ratio, HEIGHT);

        Animation.play(healthFill, "fill", FILL_DURATION, EASING,
                (element, progress) -> element.setSize(MathUtil.lerp(from, to, progress)));
    }

    private void playBounce(double peak, double rebound) {
        Animation.play(healthBar, "bounce", BOUNCE_DURATION, EASING, (element, progress) -> {
            element.setPosY(MathUtil.lerp(0, peak, progress));
            healthIcon.setPosY(MathUtil.lerp(0, peak * 0.75, progress));
        }).onComplete(first -> Animation.play(healthBar, "bounce", BOUNCE_DURATION, EASING, (element, progress) -> {
            element.setPosY(MathUtil.lerp(peak, rebound, progress));
            healthIcon.setPosY(MathUtil.lerp(peak * 0.75, rebound * 0.67, progress));
        }).onComplete(second -> Animation.play(healthBar, "bounce", BOUNCE_DURATION, EASING, (element, progress) -> {
            element.setPosY(MathUtil.lerp(rebound, 0, progress));
            healthIcon.setPosY(MathUtil.lerp(rebound * 0.67, 0, progress));
        })));
    }

    private static String formatHealth(double health, double maxHealth) {
        return NumberFormatter.formatLargeNumber(health) + "/" + NumberFormatter.formatLargeNumber(maxHealth);
    }

    private static Text createText(String value, V3 pos) {
        return new Text(value)
                .setOriginAndAlign(Relative.CENTER)
                .setColor(Palette.WHITE)
                .setPos(pos)
                .setShadow(true);
    }

}
