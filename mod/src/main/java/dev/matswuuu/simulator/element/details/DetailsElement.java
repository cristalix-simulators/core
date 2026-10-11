package dev.matswuuu.simulator.element.details;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.Texture;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.function.Consumer;

public class DetailsElement extends VerticalLayout {

    private static final double SPACING = 10;

    @Getter
    private AbstractElement<?> summary;
    @Getter
    private final HorizontalLayout summaryLayout;
    @Getter
    private final Image arrow;
    @Getter
    private final Mask contentMask;
    @Getter
    private final VerticalLayout contentLayout;

    private double summaryNaturalWidth;

    @Getter
    private boolean open;
    @Getter
    private AbstractElement<?> selectedContent;
    private Boolean outlineForced;
    private Consumer<Boolean> onToggle;
    private boolean toggleOnClick = true;
    private Consumer<Boolean> onSummaryClick;

    public DetailsElement() {
        this.summaryLayout = new HorizontalLayout(8) {
            @Override
            protected void rescale() {
                super.rescale();
                if (summaryLayout == null) {
                    return;
                }
                summaryNaturalWidth = getSize().getX();
                applyHeaderWidth();
            }
        };
        this.arrow = new Image(Texture.DROP_DOWN_ARROW.getPath());
        arrow.setOrigin(Relative.CENTER)
                .setSize(new V3(16, 16))
                .setHideFromHierarchy(true);
        summaryLayout.addChild(arrow);

        this.contentLayout = new VerticalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        this.contentMask = new Mask() {
            @Override
            protected void childUpdate(AbstractElement<?> child) {
                super.childUpdate(child);
                if (child == contentLayout) {
                    setSizeX(contentLayout.getSize().getX());
                    if (open) {
                        setSizeY(contentLayout.getSize().getY() + SPACING);
                    }
                    applyHeaderWidth();
                }
            }
        };
        contentMask.setCarveSize(0);
        contentMask.addChild(contentLayout);
        contentMask.setSize(new V3(0, 0));
        contentMask.setEnabled(false);

//        setSpacing(10);
        addChild(summaryLayout, contentMask);
        registerToggleClick(summaryLayout);
        registerToggleClick(arrow);
        trackHover(this);
        trackHover(summaryLayout);
        trackHover(arrow);
    }

    public DetailsElement setSummary(AbstractElement<?> summary) {
        if (this.summary != null) {
            summaryLayout.removeChild(this.summary);
        }
        this.summary = summary;
        if (summary != null) {
            summaryLayout.removeChild(arrow);
            summaryLayout.addChild(arrow, summary);
            registerToggleClick(summary);
            trackHover(summary);
        }
        return this;
    }

    public DetailsElement setToggleOnClick(boolean toggleOnClick) {
        this.toggleOnClick = toggleOnClick;
        return this;
    }

    public DetailsElement setOnSummaryClick(Consumer<Boolean> onSummaryClick) {
        this.onSummaryClick = onSummaryClick;
        return this;
    }

    private void registerToggleClick(AbstractElement<?> element) {
        element.registerEvent(MouseLeftClickEvent.class, event -> {
            if (onSummaryClick != null) {
                onSummaryClick.accept(open);
            }
            if (toggleOnClick) {
                toggle();
            }
        });
    }

    private void applyHeaderWidth() {
        if (summaryLayout == null || contentLayout == null) {
            return;
        }
        double target = Math.max(summaryNaturalWidth, contentLayout.getSize().getX());
        V3 size = summaryLayout.getSize();
        if (size.getX() != target) {
            summaryLayout.setSize(new V3(target, size.getY()));
        }
    }

    public DetailsElement addContent(AbstractElement<?>... children) {
        contentLayout.addChild(children);
        if (children != null) {
            for (AbstractElement<?> child : children) {
                if (child != null) {
                    child.registerEvent(MouseLeftClickEvent.class, event -> selectContent(child));
                    trackHover(child);
                }
            }
        }
        return this;
    }

    public DetailsElement removeContent(AbstractElement<?>... children) {
        contentLayout.removeChild(children);
        if (children != null && selectedContent != null) {
            for (AbstractElement<?> child : children) {
                if (child == selectedContent) {
                    selectedContent.fireEvent(new DetailsContentSelectedEvent(selectedContent, false));
                    selectedContent = null;
                    break;
                }
            }
        }
        return this;
    }

    public DetailsElement clearContent() {
        if (selectedContent != null) {
            selectedContent.fireEvent(new DetailsContentSelectedEvent(selectedContent, false));
            selectedContent = null;
        }
        contentLayout.clearChildren();
        return this;
    }

    public DetailsElement selectContent(AbstractElement<?> element) {
        if (selectedContent == element) {
            return this;
        }
        if (selectedContent != null) {
            selectedContent.fireEvent(new DetailsContentSelectedEvent(selectedContent, false));
        }
        selectedContent = element;
        if (element != null) {
            element.fireEvent(new DetailsContentSelectedEvent(element, true));
        }
        return this;
    }

    public DetailsElement setOpen(boolean open) {
        if (this.open == open) {
            return this;
        }
        this.open = open;
        animateArrow(open);
        updateOutline();
        if (onToggle != null) {
            onToggle.accept(open);
        }
        if (open) {
            contentMask.setSizeX(contentLayout.getSize().getX());
            contentMask.setEnabled(true);
            double targetY = contentLayout.getSize().getY() + SPACING;
            Animation.play(contentMask, "expand", Animation.DEFAULT_ANIMATION_SPEED, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> contentMask.setSizeY(targetY * progress));
        } else {
            double startY = contentMask.getSize().getY() + SPACING;
            Animation.play(contentMask, "expand", Animation.DEFAULT_ANIMATION_SPEED, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> contentMask.setSizeY(startY - startY * progress))
                    .onComplete(element -> {
                        if (!this.open) {
                            contentMask.setEnabled(false);
                        }
                    });
        }
        return this;
    }

    public DetailsElement toggle() {
        return setOpen(!open);
    }

    private void trackHover(AbstractElement<?> element) {
        element.registerEvent(HoverEvent.class, event -> updateOutline());
    }

    private boolean hasHoverInSubtree(AbstractElement<?> element) {
        if (!element.isEnabled()) {
            return false;
        }
        if (element.isHover()) {
            return true;
        }
        for (AbstractElement<?> child : element.getChildren()) {
            if (hasHoverInSubtree(child)) {
                return true;
            }
        }
        return false;
    }

    public DetailsElement setOutlineForced(Boolean outlineForced) {
        this.outlineForced = outlineForced;
        updateOutline();
        return this;
    }

    public DetailsElement setOnToggle(Consumer<Boolean> onToggle) {
        this.onToggle = onToggle;
        return this;
    }

    private void updateOutline() {
        boolean highlighted = outlineForced != null
                ? (outlineForced || hasHoverInSubtree(this))
                : (open || hasHoverInSubtree(this));
        Color currentOutline = getOutlineColor() != null
                ? getOutlineColor()
                : AbstractMenu.outlineColor(getColor());
        Color targetOutline = highlighted ? AbstractMenu.OUTLINE_ACTIVE : AbstractMenu.outlineColor(getColor());
        if (currentOutline.getDecimal() == targetOutline.getDecimal()) {
            return;
        }
        Animation.stop(this, "change_outline");
        Animation.play(this, "change_outline", Animation.DEFAULT_ANIMATION_SPEED,
                        highlighted ? Animation.DEFAULT_OUT_ANIMATION : Animation.DEFAULT_IN_ANIMATION,
                        (element, progress) -> setOutlineColor(currentOutline.lerpRGB(targetOutline, progress)))
                .onComplete(element -> setOutlineColor(targetOutline));
    }

    private void animateArrow(boolean open) {
        if (open) {
            Animation.play(arrow, "rotate", Animation.DEFAULT_ANIMATION_SPEED, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> arrow.setRotationZ(-180 * progress));
        } else {
            Animation.play(arrow, "rotate", Animation.DEFAULT_ANIMATION_SPEED, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> arrow.setRotationZ(-180 + 180 * progress));
        }
    }

}
