package dev.matswuuu.simulator.tutorial.hint;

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
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.effect.SimpleDrawer;
import gg.cristalix.enginex.util.TextUtil;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.function.BooleanSupplier;

public class UIHintElement extends Container implements TutorialHint {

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

    private final Text textElement;
    private final Mask mask;
    private final Container maskContainer;
    private DarkOverlay darkOverlay;

    private final V3 expandSize = new V3(16, 16);

    private AbstractElement<?> target;
    private V3 overrideOrigin;
    private V3 overrideAlign;

    /** Whether {@link #target} is tracked in place instead of being adopted as a child. */
    private boolean follow;

    private final String key;
    private BooleanSupplier condition = () -> true;
    private boolean active;

    public UIHintElement(String key) {
        this.key = key;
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

        setColor(AbstractMenu.TUTORIAL_HINT);
        addChild(maskContainer);
        // Before transform, not before render: a box written after this hint's matrix is baked
        // makes the mask and the text bake against the stale matrix, and once the box stops
        // changing nothing marks them dirty again, so they stay offset from the target.
        registerEvent(PreTransformEvent.class, event -> syncFollow());
        start();
    }

    public UIHintElement(String key, AbstractElement<?> target) {
        this(key);
        setTarget(target);
    }

    private <T extends AbstractElement<T>> void playPulseAnimation(T element) {
        // Re-read every cycle: a followed target may still be animating in when the hint starts.
        SimpleAnimation.playSize(element, maskSize().add(expandSize), 0.36, EasingFunc.EASE_OUT_CUBIC)
                .onComplete(e -> SimpleAnimation.playSize(e, maskSize(), 0.36, EasingFunc.EASE_IN_CUBIC)
                        .onComplete(this::playPulseAnimation));
    }

    private V3 maskSize() {
        return getSize().add(new V3(2, 2));
    }

    @Override
    protected void childUpdate(AbstractElement<?> child) {
        super.childUpdate(child);
        if (!follow && child == target) {
            setSize(child.getSize());
            setOrigin(overrideOrigin == null ? child.getOrigin() : overrideOrigin);
            setAlign(overrideAlign == null ? child.getAlign() : overrideAlign);
            maskContainer.setSize(child.getSize().add(expandSize.add(new V3(14, 14))));
        }
    }

    @Override
    public UIHintElement setColor(Color color) {
        mask.setOutlineColor(color);
        return this;
    }

    public UIHintElement setTarget(AbstractElement<?> target) {
        detachTarget();
        this.follow = false;

        this.target = target;
        this.darkOverlay = new DarkOverlay(this);
        darkOverlay.setRenderLayer(HINT_LAYER);

        addChild(0, this.target);
        addChild(darkOverlay);
        childUpdate(target);
        setActive(active);

        return this;
    }

    /**
     * Tracks {@code target} where it already lives instead of adopting it as a child. A graph node
     * cannot be re-parented into a hint: its container owns the node list, the links and the zoom.
     * The hint's box is refreshed every frame from the target's absolute box while the hint is
     * active. {@code null} clears the follow target.
     */
    public UIHintElement follow(AbstractElement<?> target) {
        // Re-binding the same target only rebuilds the overlay and drops its fade-in, so leave an
        // already-tracked target alone. Rebinds that change the target still go through below.
        if (target != null && this.target == target && follow) {
            return this;
        }

        boolean wasActive = active;
        detachTarget();
        if (target == null) {
            disableHint();
            return this;
        }
        this.follow = true;
        this.target = target;
        this.darkOverlay = new DarkOverlay(this);
        darkOverlay.setRenderLayer(HINT_LAYER);
        addChild(darkOverlay);
        // Preserve the visibility a mid-sequence rebind found, so the hint that is on screen when
        // the server re-pushes a payload does not blink out until the next step.
        setActive(wasActive);
        return this;
    }

    private void detachTarget() {
        if (darkOverlay != null) {
            if (!follow && this.target != null) {
                removeChild(this.target, darkOverlay);
            } else {
                removeChild(darkOverlay);
            }
            this.darkOverlay = null;
        } else if (!follow && this.target != null) {
            removeChild(this.target);
        }
        this.target = null;
        this.follow = false;
    }

    private void disableHint() {
        this.active = false;
        if (darkOverlay != null) {
            darkOverlay.setEnabled(false);
        }
        mask.setEnabled(false);
        textElement.setEnabled(false);
    }

    /**
     * Copies the followed target's absolute box onto this hint. A hint inside the same parent as
     * the target would inherit the pan and zoom; one outside it has to divide them back out, which
     * is what {@link TutorialHint} does.
     */
    private void syncFollow() {
        if (!follow || target == null || !active) {
            return;
        }
        AbstractElement<?> parent = getLastParent();
        if (parent == null) {
            return;
        }
        V3 parentScale = parent.getAbsoluteScale();
        if (parentScale.getX() == 0 || parentScale.getY() == 0) {
            return;
        }
        V3 topLeft = targetTopLeft(target);
        // TOP_LEFT keeps local (0, 0) on the highlighted corner, which is what DarkOverlay's maths
        // and the text anchors assume.
        setOriginAndAlign(Relative.TOP_LEFT);
        setSize(TutorialHint.hintSize(target.getSize(), target.getAbsoluteScale(), parentScale));
        setPos(TutorialHint.hintPos(topLeft, parent.getAbsolutePos2d(), parentScale));
        maskContainer.setSize(getSize().add(expandSize.add(new V3(14, 14))));
    }

    private V3 targetTopLeft() {
        return targetTopLeft(target);
    }

    /**
     * The target's absolute top-left corner. The baked matrix already includes the origin
     * translate, so {@code getAbsolutePos2d()} is the corner whatever the target's origin is.
     */
    private static V3 targetTopLeft(AbstractElement<?> target) {
        return target.getAbsolutePos2d();
    }

    public static String formatText(String text, Color color) {
        String textColor = "¨" + color.getHexRGB();
        String localizedText = TextUtil.getLocalizedText(text);
        return localizedText.replaceAll("@color@", textColor);
    }

    public UIHintElement setText(String text) {
        textElement.setValue(formatText(text, mask.getOutlineColor()));
        return this;
    }

    public UIHintElement setAutoSkip(double autoSkip) {
        textElement.setAutoSkip(autoSkip);
        return this;
    }

    public UIHintElement setTextOriginAndAlign(V3 origin, V3 align) {
        textElement.setOrigin(origin);
        textElement.setAlign(align);
        return this;
    }

    public UIHintElement setOverrideOrigin(V3 overrideOrigin) {
        this.overrideOrigin = overrideOrigin;
        childUpdate(target);
        return this;
    }

    public UIHintElement setOverrideAlign(V3 overrideAlign) {
        this.overrideAlign = overrideAlign;
        childUpdate(target);
        return this;
    }

    @Override
    public String getKey() {
        return key;
    }

    public UIHintElement setCondition(BooleanSupplier condition) {
        this.condition = condition;
        return this;
    }

    @Override
    public boolean isConditionMet() {
        return condition.getAsBoolean();
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void setActive(boolean active) {
        if (target == null) return;

        this.active = active;
        childUpdate(target);
        darkOverlay.setEnabled(active);
        mask.setEnabled(active);
        textElement.setEnabled(active);
    }

    @Override
    public boolean isAvailable() {
        return target != null;
    }

    @Override
    public boolean isTargetHovered() {
        if (target == null) {
            return false;
        }

        Minecraft minecraft = Enginex.getMinecraft();
        ScaledResolution resolution = Enginex.getClientApi().resolution();
        double scaledW = resolution.getScaledWidth_double();
        double scaledH = resolution.getScaledHeight_double();
        double mouseX = Mouse.getX() * scaledW / minecraft.getDisplayWidth();
        double mouseY = scaledH - Mouse.getY() * scaledH / minecraft.getDisplayHeight();

        V3 targetPos = targetTopLeft();
        V3 targetSize = target.getSize();
        V3 targetScale = target.getAbsoluteScale();
        double left = targetPos.getX();
        double top = targetPos.getY();
        double right = left + targetSize.getX() * targetScale.getX();
        double bottom = top + targetSize.getY() * targetScale.getY();

        return mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= bottom;
    }

    @Override
    public void start() {
        syncFollow();
        if (target == null) return;

        darkOverlay.setAlpha(0);
        SimpleAnimation.playAlpha(darkOverlay, 1, 0.25, Animation.DEFAULT_OUT_ANIMATION);

        ScaledResolution resolution = Enginex.getClientApi().resolution();
        V3 screenSize = new V3(resolution.getScaledWidth_double(), resolution.getScaledHeight_double())
                .multiply(resolution.getScaleFactor())
                .multiply(1.2);

        mask.setSize(screenSize);
        SimpleAnimation.playSize(
                mask,
                maskSize(),
                0.3,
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

            V3 targetPos = targetTopLeft(target);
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
