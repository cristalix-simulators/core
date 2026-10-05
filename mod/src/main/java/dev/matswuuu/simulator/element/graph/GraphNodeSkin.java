package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;

/**
 * The look of a single graph node, owned by its {@link GraphNodeElement} and built into
 * that element as its children. Draw order, as the owner collects them:
 * <ol>
 * <li>{@code plate} — a {@link CarvedRectangle} in the plate colour, faded by state,
 * drawn only while the node has no frame texture of its own;</li>
 * <li>{@code frame} — the per state frame texture, disabled when the node has none;</li>
 * <li>{@code icon} — a {@link Container} at {@code ICON_SIZE_FACTOR} of the node size
 * with the icon {@link CompoundDisplay} inside it.</li>
 * </ol>
 *
 * <p>Nothing is stored from a constructor argument but the element itself: the state, the
 * frames, the icon and the size are all read back from it, so the element stays the single
 * source of truth and this class only reacts to it.
 *
 * <p>The pulse and the hover tint never reach the plate and the frame at the same time:
 * {@code framed} decides which of the two a highlight is drawn on.
 *
 * <p><b>The path marker.</b> One thing does not come from the node state:
 * {@link #setOnPath(boolean)} marks the node as part of a chain the consumer resolved — with
 * {@link GraphPathFinder} it walks from one node back to the first completed one — and it
 * changes the look in two ways. A node on the chain resolves its frame as
 * {@link GraphNodeState#AVAILABLE} until it is taken, so a closed node paints the open frame
 * and reads as reachable; and it holds a white outline at {@link #PATH_OUTLINE_ALPHA} for as
 * long as it is on the chain.
 *
 * <p>A node whose <b>frame state</b> has a texture of its own gets only the first of the two.
 * On the chain the frame state is {@link GraphNodeState#AVAILABLE}, so the question is
 * whether the node's frames carry an {@code available} texture, not whether they carry one
 * for the state it is really in: a closed node configured with a {@code locked} texture and
 * no {@code available} one does get the outline, the same node with both does not. That gate
 * is the donor's and is kept as it is — {@code applyPulse} returns before the chain branch is
 * ever reached — and a node that loses the outline answers the same question with the frame
 * it switched to.
 */
public class GraphNodeSkin {

    private static final double CARVE_FACTOR = 0.1;
    /** Fraction of the node size taken by the icon. */
    private static final double ICON_SIZE_FACTOR = 0.65;
    /** How much the icon of a locked node dims. */
    private static final double ICON_DIM_ALPHA = 0.75;
    /** Outline alpha of a node that sits on the chain the consumer is pointing at. */
    private static final double PATH_OUTLINE_ALPHA = 0.9;
    private static final double PULSE_MIN_ALPHA = 0.2;
    private static final double PULSE_MAX_ALPHA = 1.0;
    /** How much the frame fades at the lowest point of the pulse. */
    private static final double FRAME_PULSE_MIN_ALPHA = 0.55;
    private static final double ALPHA_MAXED = 1.0;
    private static final double ALPHA_PARTIAL = 0.82;
    private static final double ALPHA_AVAILABLE = 0.62;
    /** Requirements met, but there are not enough points. */
    private static final double ALPHA_DIM_AVAILABLE = 0.42;
    private static final double ALPHA_LOCKED = 0.28;

    private final GraphNodeElement node;

    /** Assetless backing: one plate colour, the same for every node by default. */
    private final CarvedRectangle plate;

    /** Backing with assets: a frame picture per state. */
    private final Image frameImage;

    private final Container iconContainer;

    /** {@code null} when the node carries no icon to draw. */
    private CompoundDisplay iconElement;

    /** The display {@link #iconElement} was built from, so a state refresh does not rebind it. */
    private Display iconSource;

    // The ported code derived this from the talent node kind. A kind is a talent concept,
    // so the plate colour became a plain value the consumer assigns.
    private Color plateColor = AbstractMenu.GRAPH_NODE_PLATE.clone();

    /** A frame is drawn right now, not a plate. */
    private boolean framed;
    private boolean pulsing;
    private boolean onPath;
    private boolean hovered;

    public GraphNodeSkin(Container owner, GraphNodeElement node) {
        this.node = node;

        // The add order is the draw order.
        plate = new CarvedRectangle();
        plate.setOriginAndAlign(Relative.CENTER)
                .setInteractive(false);
        owner.addChild(plate);

        frameImage = new Image();
        frameImage.setOriginAndAlign(Relative.CENTER)
                .setInteractive(false)
                .setEnabled(false);
        owner.addChild(frameImage);

        iconContainer = new Container()
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false);
        owner.addChild(iconContainer);

        // The ported code sized the children from a size passed into the constructor,
        // because its owner knew the node size up front. Here the consumer assigns the size
        // after the element is built, so the sizing is deferred to layout(), which the
        // element calls from its setSize override.
        layout();
    }

    /**
     * Positions and sizes the three children from the node's current size. Every child is
     * origin and align {@code CENTER} on an empty offset, so the node centre is also theirs.
     */
    public void layout() {
        V3 size = node.getSize();
        V3 iconBox = iconBox();

        plate.setPos(new V3()).setSize(size).setCarveSize(Math.min(size.getX(), size.getY()) * CARVE_FACTOR);
        frameImage.setPos(new V3()).setSize(size);
        iconContainer.setPos(new V3()).setSize(iconBox);
        if (iconElement != null) {
            iconElement.setSize(iconBox);
        }
    }

    public void applyState() {
        refresh();
        refreshIcon();
    }

    public void setHovered(boolean hovered) {
        this.hovered = hovered;
        refreshPlate();
    }

    /**
     * Marks the node as part of the chain the consumer is pointing at, which is what the
     * white outline is for: it walks the chain from the hovered node back to the first
     * completed one, so the viewer sees which quests the hover is about to unlock.
     */
    public void setOnPath(boolean onPath) {
        if (this.onPath == onPath) return;
        this.onPath = onPath;

        // The path changes the frame texture, and applyState is only called on a state
        // packet, so a state refresh alone would leave the old frame up.
        refresh();
    }

    /** The colour of the plate, the node backing drawn while there is no frame texture. */
    public GraphNodeSkin setPlateColor(Color color) {
        this.plateColor = color == null ? AbstractMenu.GRAPH_NODE_PLATE.clone() : color.clone();
        refreshPlate();
        return this;
    }

    /** @param pulse the affordable pulse, 0 at the dimmest point and 1 at the brightest */
    public void applyPulse(double pulse) {
        // A node with its own texture for this state does not pulse.
        if (frameShowsState()) {
            pulsing = false;
            return;
        }

        // The chain is highlighted on every pulse tick, so the outline of a node that has no
        // affordable pulse of its own is re-stated as often as one that does.
        if (onPath) {
            applyHighlight(AbstractMenu.GRAPH_NODE_FRAME, PATH_OUTLINE_ALPHA);
            pulsing = true;
            return;
        }

        // Only AFFORDABLE blinks: on a node the viewer cannot pay for it would be a false
        // promise. The node state is read here rather than the frame state: on the chain a
        // node resolves as AVAILABLE, and an affordable node that is on the chain still has
        // to keep blinking, or it would go quiet exactly while the viewer is looking at it.
        if (nodeState() != GraphNodeState.AFFORDABLE) {
            if (pulsing) {
                pulsing = false;
                clearHighlight();
            }
            return;
        }

        pulsing = true;
        applyHighlight(plateColor, MathUtil.lerp(PULSE_MIN_ALPHA, PULSE_MAX_ALPHA, pulse));
    }

    private void refresh() {
        framed = applyFrame();
        plate.setEnabled(!framed);
        refreshPlate();
    }

    /** @return false when there are no frames and the plate is drawn instead */
    private boolean applyFrame() {
        GraphNodeFrames frames = frames();
        String texture = frames == null ? null : frames.forState(frameState());
        if (texture == null || texture.isEmpty()) {
            frameImage.setEnabled(false);
            return false;
        }

        frameImage.setEnabled(true);
        frameImage.setTexture(SimulatorTexture.resolve(texture));
        frameImage.setColor(frameColor());
        return true;
    }

    /**
     * The state the frame texture is resolved from.
     *
     * <p>A node on the chain resolves as {@link GraphNodeState#AVAILABLE} while it is not
     * taken yet: the frame a closed node would draw says "you cannot have this", and on the
     * chain that is the wrong answer, because the chain is the list of what the hover is
     * about to unlock. A taken node keeps its own frame, it has nothing left to promise.
     *
     * <p>This is the <b>frame</b> state and nothing else. The plate alpha, the dimmed icon
     * and the affordable pulse all read {@link #nodeState()} instead, so a node on the chain
     * is not also re-stated as open by its plate: those are answers about what the node
     * <i>is</i>, and the chain does not change what it is.
     */
    private GraphNodeState frameState() {
        GraphNodeState state = nodeState();
        return onPath && !state.isTaken() ? GraphNodeState.AVAILABLE : state;
    }

    /**
     * The state the node is actually in, {@code LOCKED} while a foreign consumer never set
     * one — {@link GraphNodeElement} normalises it too; this is the belt to that braces.
     */
    private GraphNodeState nodeState() {
        GraphNodeState state = node.getState();
        return state == null ? GraphNodeState.LOCKED : state;
    }

    private boolean frameShowsState() {
        GraphNodeFrames frames = frames();
        return framed && frames != null && frames.hasOwn(frameState());
    }

    /** Closed states without a texture of their own are greyed, otherwise they cannot be told apart from the available ones. */
    private Color frameColor() {
        return frames().isDimmed(frameState())
                ? AbstractMenu.GRAPH_LOCKED.clone()
                : AbstractMenu.GRAPH_NODE_FRAME.clone();
    }

    private void applyHighlight(Color color, double alpha) {
        if (framed) {
            frameImage.setColor(AbstractMenu.GRAPH_NODE_FRAME.clone()
                    .setAlpha(MathUtil.lerp(FRAME_PULSE_MIN_ALPHA, 1, alpha)));
        } else {
            plate.setOutlineColor(color.clone().setAlpha(alpha));
        }
    }

    private void clearHighlight() {
        if (framed) {
            frameImage.setColor(frameColor());
        } else {
            plate.setOutlineColor(null);
        }
    }

    private void refreshPlate() {
        // applyPulse owns the frame colour.
        if (framed) return;

        Color target = hovered
                ? AbstractMenu.hoverColor(plateColor)
                : plateColor;

        plate.smoothChangeColor(target.clone().setAlpha(alphaOf(nodeState())), 0.1);
    }

    private void refreshIcon() {
        Display display = node.getDisplay();
        if (display == null) {
            removeIcon();
            return;
        }

        if (display != iconSource) {
            iconSource = display;
            if (iconElement == null) {
                iconElement = newIcon(display);
                iconContainer.addChild(iconElement);
            } else {
                bindIcon(iconElement, display);
            }
        }

        // setAlpha returns a new colour instead of mutating the one it is given — the
        // channels of a Color are final — so the returned instance is the one that has to
        // go onto the element.
        iconElement.setColor(iconElement.getColor().setAlpha(isDim() ? ICON_DIM_ALPHA : ALPHA_MAXED));
    }

    private void removeIcon() {
        if (iconElement == null) return;

        iconContainer.removeChild(iconElement);
        iconElement = null;
        iconSource = null;
    }

    /**
     * One element per node, whatever the icon kind is: a model or an item icon goes
     * through {@link CompoundDisplay#apply(Display)}, which picks the renderer from the
     * display it is given, a plain texture is bound as it is. A node with no icon at all,
     * which is what an icon type the client cannot draw deserialises to, keeps an empty
     * container and no element.
     */
    private CompoundDisplay newIcon(Display display) {
        CompoundDisplay element = new CompoundDisplay();
        bindIcon(element, display);
        return element.setOriginAndAlign(Relative.CENTER)
                .setSize(iconBox())
                .setInteractive(false);
    }

    private void bindIcon(CompoundDisplay element, Display display) {
        if (display instanceof TextureDisplay && ((TextureDisplay) display).isValid()) {
            // Bound straight away: the String overload of setTexture goes through
            // SimulatorTexture.loadRemote, which chats a line per node and defers the bind
            // behind a download that a local texture does not need.
            element.setTexture(SimulatorTexture.resolve(((TextureDisplay) display).getPath()));
        } else {
            element.apply(display);
        }
    }

    private boolean isDim() {
        GraphNodeState state = nodeState();
        return state == GraphNodeState.LOCKED || state == GraphNodeState.EXCLUDED;
    }

    private double alphaOf(GraphNodeState state) {
        switch (state) {
            case MAXED:
                return ALPHA_MAXED;
            case PARTIAL:
                return ALPHA_PARTIAL;
            case AFFORDABLE:
                return ALPHA_AVAILABLE;
            case AVAILABLE:
                return ALPHA_DIM_AVAILABLE;
            default:
                return ALPHA_LOCKED;
        }
    }

    private V3 iconBox() {
        V3 size = node.getSize();
        double side = Math.min(size.getX(), size.getY()) * ICON_SIZE_FACTOR;
        return new V3(side, side);
    }

    private GraphNodeFrames frames() {
        return node.getFrames();
    }

    // Not ported with the rest of the purchase affordance: the donor also drew a rank badge
    // in the corner of a node, counting how many points had gone into it across its ranks. A
    // rank is not a thing a graph node here has — a quest is either completed or it is not,
    // and it is completed once.
}
