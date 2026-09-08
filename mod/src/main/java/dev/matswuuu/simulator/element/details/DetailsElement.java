package dev.matswuuu.simulator.element.details;

import gg.cristalix.enginex.Texture;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class DetailsElement extends VerticalLayout {

    private static final double ANIMATION_DURATION = 0.13;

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
    @Getter
    private boolean open;
    @Getter
    private AbstractElement<?> selectedContent;
    private double summaryNaturalWidth;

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
                .setSpacing(8);
        this.contentMask = new Mask() {
            @Override
            protected void childUpdate(AbstractElement<?> child) {
                super.childUpdate(child);
                if (child == contentLayout) {
                    setSizeX(contentLayout.getSize().getX());
                    if (open) {
                        setSizeY(contentLayout.getSize().getY());
                    }
                    applyHeaderWidth();
                }
            }
        };
        contentMask.addChild(contentLayout);
        contentMask.setSize(new V3(0, 0));
        contentLayout.setEnabled(false);

        setSpacing(10);
        addChild(summaryLayout, contentMask);
        registerToggleClick(summaryLayout);
        registerToggleClick(arrow);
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
        }
        return this;
    }

    private void registerToggleClick(AbstractElement<?> element) {
        element.registerEvent(MouseLeftClickEvent.class, event -> toggle());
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
        if (open) {
            contentMask.setSizeX(contentLayout.getSize().getX());
            contentLayout.setEnabled(true);
            double targetY = contentLayout.getSize().getY();
            Animation.play(contentMask, "expand", ANIMATION_DURATION, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> contentMask.setSizeY(targetY * progress));
        } else {
            double startY = contentMask.getSize().getY();
            Animation.play(contentMask, "expand", ANIMATION_DURATION, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> contentMask.setSizeY(startY - startY * progress))
                    .onComplete(element -> {
                        if (!this.open) {
                            contentLayout.setEnabled(false);
                        }
                    });
        }
        return this;
    }

    public DetailsElement toggle() {
        return setOpen(!open);
    }

    private void animateArrow(boolean open) {
        if (open) {
            Animation.play(arrow, "rotate", ANIMATION_DURATION, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> arrow.setRotationZ(-180 * progress));
        } else {
            Animation.play(arrow, "rotate", ANIMATION_DURATION, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> arrow.setRotationZ(-180 + 180 * progress));
        }
    }

}
