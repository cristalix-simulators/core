package dev.matswuuu.simulator.tutorial;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.game.Minecraft;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.ScaledResolution;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.AbstractEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.effect.SimpleDrawer;
import gg.cristalix.enginex.util.TextUtil;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public class TutorialHintElement extends Container {

    private static final double OVERLAY_ALPHA = 0.5;
    /**
     * Render layer the hint draws on, above the layer-0 menu content it highlights and below
     * every modal. Layers composite in ascending order ({@code LayeredFrameBuffer#endDrawFrame}),
     * and enginex numbers modals {@code 100 + modalCount - index} in
     * {@code AbstractGuiScreen#setupModals}, so the lowest layer a modal can ever get is 101 —
     * a hint below that is dimmed by the modal background and covered by the modal instead of
     * floating over it. It has to stay above 0 as well, or the dim would land in the menu's own
     * layer and only darken what was drawn before it. The mask and the text sit inside
     * {@link #maskContainer}, so the engine adds this layer a second time to their total; that
     * is what keeps them over the dim without ever reaching the modals.
     */
    private static final long HINT_LAYER = 10;

    private final AbstractElement<?> target;
    private final Text textElement;
    private final Mask mask;
    private final Container maskContainer;
    private final DarkOverlay darkOverlay;

    private final V3 expandSize = new V3(16, 16);

    private V3 overrideOrigin;
    private V3 overrideAlign;

    private TutorialSequence sequence;
    /**
     * A required hint is not dismissed by an arbitrary click: it stays on screen until
     * {@link #complete()} is called, and while it is shown, clicks outside its target are
     * swallowed so the player can only perform the action it points at.
     */
    private boolean required;

    boolean active;

    public TutorialHintElement(AbstractElement<?> target) {
        this.target = target;
        this.textElement = new Text()
                .setAutoSkip(290)
                .setRenderLayer(HINT_LAYER);
        this.mask = new Mask()
                .setOriginAndAlign(Relative.CENTER)
                .setRenderLayer(HINT_LAYER);
        this.maskContainer = new Container()
                .setOriginAndAlign(Relative.CENTER)
                .addChild(mask, textElement)
                .setRenderLayer(HINT_LAYER);
        this.darkOverlay = new DarkOverlay(this);
        darkOverlay.setRenderLayer(HINT_LAYER);

        setColor(AbstractMenu.TUTORIAL_HINT);
        addChild(target, maskContainer, darkOverlay);
        childUpdate(target);
        playAppearAnimation();
    }

    private <T extends AbstractElement<T>> void playPulseAnimation(T element) {
        V3 size = element.getSize();
        SimpleAnimation.playSize(element, size.add(expandSize), 0.36, EasingFunc.EASE_OUT_CUBIC)
                .onComplete(e -> SimpleAnimation.playSize(e, size, 0.36, EasingFunc.EASE_IN_CUBIC).onComplete(this::playPulseAnimation));
    }

    @Override
    protected void childUpdate(AbstractElement<?> child) {
        super.childUpdate(child);
        if (child == target) {
            setSize(child.getSize());
            setOrigin(overrideOrigin == null ? child.getOrigin() : overrideOrigin);
            setAlign(overrideAlign == null ? child.getAlign() : overrideAlign);
            maskContainer.setSize(child.getSize().add(expandSize.add(new V3(14, 14))));
        }
    }

    @Override
    public TutorialHintElement setColor(Color color) {
        mask.setOutlineColor(color);
        return this;
    }

    public String getTextColor() {
        return "¨" + mask.getOutlineColor().getHexRGB();
    }

    public TutorialHintElement setText(String text) {
        String localizedText = TextUtil.getLocalizedText(text);
        localizedText = localizedText.replaceAll("%color%", getTextColor());
        textElement.setValue(localizedText);
        return this;
    }

    public TutorialHintElement setAutoSkip(double autoSkip) {
        textElement.setAutoSkip(autoSkip);
        return this;
    }

    public TutorialHintElement setTextOriginAndAlign(V3 origin, V3 align) {
        textElement.setOrigin(origin);
        textElement.setAlign(align);
        return this;
    }

    public TutorialHintElement setOverrideOrigin(V3 overrideOrigin) {
        this.overrideOrigin = overrideOrigin;
        childUpdate(target);
        return this;
    }

    public TutorialHintElement setOverrideAlign(V3 overrideAlign) {
        this.overrideAlign = overrideAlign;
        childUpdate(target);
        return this;
    }

    public boolean isActive() {
        return active;
    }

    public TutorialHintElement setActive(boolean active) {
        this.active = active;
        darkOverlay.setEnabled(active);
        mask.setEnabled(active);
        textElement.setEnabled(active);
        return this;
    }

    public boolean isRequired() {
        return required;
    }

    public TutorialHintElement setRequired(boolean required) {
        this.required = required;
        return this;
    }

    /**
     * Completes this hint when the target fires the given event, e.g.
     * {@code ButtonLeftActionEvent} for a button the player has to press. For actions
     * that do not surface as an event on the target itself, call {@link #complete()}.
     */
    public <E extends AbstractEvent> TutorialHintElement completeOn(Class<E> eventClass) {
        target.registerEvent(eventClass, event -> complete());
        return this;
    }

    /**
     * Advances the sequence past this hint if it is the one currently shown; a no-op
     * otherwise, so the action can be reported unconditionally.
     */
    public void complete() {
        if (sequence != null) {
            sequence.complete(this);
        }
    }

    void setSequence(TutorialSequence sequence) {
        this.sequence = sequence;
    }

    boolean isTargetHovered() {
        Minecraft minecraft = Enginex.getMinecraft();
        ScaledResolution resolution = Enginex.getClientApi().resolution();
        double scaledW = resolution.getScaledWidth_double();
        double scaledH = resolution.getScaledHeight_double();
        double mouseX = Mouse.getX() * scaledW / minecraft.getDisplayWidth();
        double mouseY = scaledH - Mouse.getY() * scaledH / minecraft.getDisplayHeight();

        V3 targetPos = target.getAbsolutePos2d();
        V3 targetSize = target.getSize();
        V3 targetScale = target.getAbsoluteScale();
        double left = targetPos.getX();
        double top = targetPos.getY();
        double right = left + targetSize.getX() * targetScale.getX();
        double bottom = top + targetSize.getY() * targetScale.getY();

        return mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= bottom;
    }

    public void playAppearAnimation() {
        darkOverlay.setAlpha(0);
        SimpleAnimation.playAlpha(darkOverlay, 1, 0.5, Animation.DEFAULT_OUT_ANIMATION);

        mask.setSize(new V3(10_000, 10_000));
        SimpleAnimation.playSize(
                mask,
                target.getSize().add(new V3(2, 2)),
                0.5,
                Animation.DEFAULT_OUT_ANIMATION
        ).onComplete(this::playPulseAnimation);
    }

    private static class DarkOverlay extends Container {

        private final AbstractElement<?> target;

        DarkOverlay(AbstractElement<?> target) {
            this.target = target;
        }

        @Override
        public void render(double partialTicks, double mouseX, double mouseY) {
            V3 myPos = getAbsolutePos2d();
            V3 myScale = getAbsoluteScale();

            ScaledResolution resolution = Enginex.getClientApi().resolution();
            double scaledW = resolution.getScaledWidth_double();
            double scaledH = resolution.getScaledHeight_double();

            double localLeft = -myPos.getX() / myScale.getX();
            double localTop = -myPos.getY() / myScale.getY();
            double localRight = (scaledW - myPos.getX()) / myScale.getX();
            double localBottom = (scaledH - myPos.getY()) / myScale.getY();

            V3 targetPos = target.getAbsolutePos2d();
            V3 targetSize = target.getSize();
            V3 targetScale = target.getAbsoluteScale();
            double tsw = targetSize.getX() * targetScale.getX();
            double tsh = targetSize.getY() * targetScale.getY();

            double cutLeft = (targetPos.getX() - myPos.getX()) / myScale.getX();
            double cutTop = (targetPos.getY() - myPos.getY()) / myScale.getY();
            double cutRight = (targetPos.getX() + tsw - myPos.getX()) / myScale.getX();
            double cutBottom = (targetPos.getY() + tsh - myPos.getY()) / myScale.getY();

            GlStateManager.enableStencil();
            GlStateManager.stencilMask(0xFF);
            GlStateManager.clearStencil(0);
            GlStateManager.clear(GL11.GL_STENCIL_BUFFER_BIT);

            GlStateManager.stencilFunc(GL11.GL_ALWAYS, 1, 0xFFFFFFFF);
            GlStateManager.stencilOp(GL11.GL_REPLACE, GL11.GL_REPLACE, GL11.GL_REPLACE);
            GlStateManager.colorMask(false, false, false, false);

            GlStateManager.disableTexture2D();
            SimpleDrawer.drawRect(cutLeft, cutTop, cutRight, cutBottom);
            GlStateManager.enableTexture2D();

            GlStateManager.colorMask(true, true, true, true);
            GlStateManager.stencilFunc(GL11.GL_NOTEQUAL, 1, 0xFFFFFFFF);
            GlStateManager.stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
            GlStateManager.stencilMask(0);

            GlStateManager.disableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(
                    GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA
            );
            GlStateManager.color(0, 0, 0, (float) (OVERLAY_ALPHA * getAbsoluteAlpha()));

            SimpleDrawer.drawRect(localLeft, localTop, localRight, localBottom);

            GlStateManager.disableBlend();
            GlStateManager.enableTexture2D();
            GlStateManager.disableStencil();
        }
    }

}
