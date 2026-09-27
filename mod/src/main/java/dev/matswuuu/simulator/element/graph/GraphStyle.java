package dev.matswuuu.simulator.element.graph;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;

/**
 * Plain data holder for the graph background: the scene image, the decor drifting on
 * top of it and the dotted grid options. A consumer fills it in from its own config and
 * hands it to {@link GraphBackgroundElement#setStyle(GraphStyle)}, which owns the
 * renderers that read it.
 *
 * <p>{@link #decorTextures} and {@link #backgroundTexture} hold raw texture
 * <em>paths</em>, local or remote, not {@code Display} objects: they are resolved through
 * {@code SimulatorTexture.resolve} once, where they are owned — the background in the
 * {@link GraphSceneRenderer} constructor, each decor sprite in its own.
 *
 * <p><b>The size setters normalise.</b> {@code backgroundWidth} and
 * {@code backgroundHeight} floor at {@code 1}, {@code decorCount} at {@code 0} and
 * {@code decorFrames} at {@code 1}, so a zero or negative value off a config cannot reach
 * a renderer: a zero source size is a division by zero in {@code drawStretched} and turns
 * the background quad into {@code NaN} vertices, and zero decor frames is a division by
 * zero in the frame step and turns every decor quad's texture coordinates into
 * {@code NaN}. The clamp lives here rather than in one consumer so the invariant holds
 * for every future one.
 *
 * <p>What a talent-tree style also carried and this one deliberately does not:
 * <ul>
 * <li>the {@code frames} map — it was keyed by node kind, a talent concept; a node now
 * carries its own frames or none;</li>
 * <li>{@code coloredLinks}, {@code animatedLinks}, {@code linkColor} and
 * {@code activeLinkColor} — no consumer configures them, and whether a link animates is
 * decided from the state of the nodes it joins;</li>
 * <li>{@code minZoom} and {@code maxZoom} — the camera owns zoom, not the style;</li>
 * <li>every JSON method ({@code deserialize} and the frames-map builder) — there is no
 * parsing here, so nothing pulls in gson.</li>
 * </ul>
 */
@Getter
@Accessors(chain = true)
public class GraphStyle {

    /** Scene image path, {@code null} for a plain background. */
    @Setter
    private String backgroundTexture;

    /** How much the background travels with the graph: 0 - pinned to the screen, 1 - on par with the nodes. */
    @Setter
    private double backgroundParallax = 0.25;

    @Setter
    private GraphBackgroundMode backgroundMode = GraphBackgroundMode.FILL;

    /** Source size of the scene image, floored at {@code 1} by the setter. */
    private int backgroundWidth = 1920;

    /** Source height of the scene image, floored at {@code 1} by the setter. */
    private int backgroundHeight = 1080;

    /** Decor texture paths, cycled over {@link #decorCount} sprites. */
    @Setter
    private List<String> decorTextures = new ArrayList<>();

    /** How many decor sprites, floored at {@code 0} by the setter. */
    private int decorCount = 18;

    /** Frames per decor texture, floored at {@code 1} by the setter. */
    private int decorFrames = 1;

    @Setter
    private boolean dottedBackground = true;

    @Setter
    private GraphLinkColors linkColors = new GraphLinkColors();

    public boolean hasBackgroundTexture() {
        return backgroundTexture != null && !backgroundTexture.isEmpty();
    }

    public boolean hasDecor() {
        return decorTextures != null && !decorTextures.isEmpty() && decorCount > 0;
    }

    /** @param backgroundWidth floored at {@code 1}: the stretched background divides the view by it */
    public GraphStyle setBackgroundWidth(int backgroundWidth) {
        this.backgroundWidth = Math.max(1, backgroundWidth);
        return this;
    }

    /** @param backgroundHeight floored at {@code 1}: the stretched background divides the view by it */
    public GraphStyle setBackgroundHeight(int backgroundHeight) {
        this.backgroundHeight = Math.max(1, backgroundHeight);
        return this;
    }

    /** @param decorCount floored at {@code 0}, which is a graph with no decor at all */
    public GraphStyle setDecorCount(int decorCount) {
        this.decorCount = Math.max(0, decorCount);
        return this;
    }

    /** @param decorFrames floored at {@code 1}: the frame step is {@code 1 / decorFrames} */
    public GraphStyle setDecorFrames(int decorFrames) {
        this.decorFrames = Math.max(1, decorFrames);
        return this;
    }

}
