package dev.matswuuu.simulator.element.menu;

import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.header.Footer;
import dev.matswuuu.simulator.element.header.Header;
import dev.matswuuu.simulator.tutorial.TutorialMenu;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import lombok.Getter;

import java.util.*;

public abstract class AbstractMenu extends AbstractCanvasMenu<VerticalLayout> implements TutorialMenu {

    // Surfaces
    public static final Color BACKGROUND_COLOR = Palette.GRAY_DARK_62;
    public static final Color ROW_BACKGROUND = Palette.GRAY_DARK_62;
    public static final Color ROW_BACKGROUND_ALTERNATE = Palette.GRAY_62;
    public static final Color SURFACE_MUTED = Palette.GRAY_MIDDLE_62;
    public static final Color SURFACE_DIM = Palette.BLACK_62;
    public static final Color SURFACE_DIM_HOVER = Palette.GRAY_DARK_86;
    public static final Color SURFACE_ICON_BACKDROP = Palette.BLACK_28;
    public static final Color SURFACE_RAISED = Palette.GRAY_62;
    public static final Color SURFACE_DIVIDER = Palette.GRAY_28;
    public static final Color OVERLAY_BACKGROUND = Palette.GREY_MIDDLE;
    public static final Color OVERLAY_BORDER = Palette.GREY_DARK;

    // Scroll bars
    public static final Color SCROLL_BAR = Palette.GREY_DARK_62;
    public static final Color SCROLL_HANDLE = Palette.GRAY_62;

    // Text
    public static final Color TEXT_PRIMARY = Palette.WHITE;
    public static final Color TEXT_SECONDARY = Palette.GRAY_62;
    public static final Color TEXT_MUTED = Palette.GRAY;
    public static final Color TEXT_HOVER = Palette.GRAY_LIGHT;
    public static final Color TEXT_HOVER_MUTED = Palette.GRAY_LIGHT_28;
    public static final Color TEXT_HINT = MinecraftColor.MINECRAFT_7;

    // Semantic accents, shared by text, outlines and fills
    public static final Color ACCENT = Palette.BLUE;
    public static final Color ACCENT_HOVER = Palette.BLUE_LIGHT;
    public static final Color SUCCESS = Palette.GREEN;
    public static final Color SUCCESS_HOVER = Palette.GREEN_LIGHT;
    public static final Color SUCCESS_MUTED = Palette.GREEN_62;
    public static final Color DANGER = Palette.RED;
    public static final Color DANGER_HOVER = Palette.RED_LIGHT;
    public static final Color DANGER_MUTED = Palette.RED_62;

    // Outlines
    public static final Color OUTLINE_SUBTLE = Palette.WHITE_28;
    public static final Color OUTLINE_MUTED = Palette.GRAY_28;
    public static final Color OUTLINE_ACTIVE = ACCENT;

    // Buttons
    public static final ButtonColor SELECTABLE_BUTTON = ButtonColor.GRAY_62
            .withHoverColor(ButtonColor.GRAY_62.getDefaultColor())
            .withActiveColor(ButtonColor.GRAY_62.getDefaultColor())
            .withNonActiveColor(ButtonColor.GRAY_62.getDefaultColor())
            .withActiveOutlineColor(OUTLINE_ACTIVE)
            .withHoverOutlineColor(ACCENT_HOVER)
            .withNonActiveOutlineColor(OUTLINE_ACTIVE);
    public static final ButtonColor PRIMARY_BUTTON = ButtonColor.BLUE;
    public static final ButtonColor SUCCESS_BUTTON = ButtonColor.GREEN;
    public static final ButtonColor DANGER_BUTTON = ButtonColor.RED;
    public static final ButtonColor WARNING_BUTTON = ButtonColor.YELLOW;
    public static final ButtonColor FEATURE_BUTTON = ButtonColor.PURPLE;
    public static final ButtonColor NEUTRAL_BUTTON = ButtonColor.GRAY_62;
    public static final ButtonColor REMOVE_BUTTON = ButtonColor.RED_62;
    public static final ButtonColor EXTERNAL_PAGE_ICON = ButtonColor.ORANGE_62;
    public static final ButtonColor ITEM_BUTTON = NEUTRAL_BUTTON
            .withNonActiveColor(Palette.GREEN_62)
            .withNonActiveOutlineColor(Palette.getOutlineColor(Palette.GREEN_62));
    public static final ButtonColor HUD_BUTTON = new ButtonColor(
            SURFACE_DIM,
            SURFACE_DIM_HOVER,
            SURFACE_MUTED,
            SCROLL_HANDLE
    );

    // Rarity
    public static final Color RARITY_RARE = Palette.BLUE;
    public static final Color RARITY_EPIC = Palette.PURPLE_LIGHT;
    public static final Color RARITY_LEGENDARY = Palette.YELLOW_LIGHT;
    public static final Color RARITY_MYTHIC = Palette.RED_LIGHT;
    public static final Color RARITY_SECRET = new Color("#8cb8ff");
    public static final ButtonColor RARITY_RARE_BUTTON = ButtonColor.BLUE;
    public static final ButtonColor RARITY_EPIC_BUTTON = ButtonColor.PURPLE;
    public static final ButtonColor RARITY_LEGENDARY_BUTTON = ButtonColor.YELLOW;
    public static final ButtonColor RARITY_MYTHIC_BUTTON = ButtonColor.RED;
    public static final ButtonColor RARITY_SECRET_BUTTON = new ButtonColor(
            RARITY_SECRET,
            RARITY_SECRET,
            RARITY_SECRET,
            RARITY_SECRET
    );
    public static final ButtonColor RARITY_NONE_BUTTON = ButtonColor.GRAY;

    // Quest graph
    public static final Color GRAPH_NODE_PLATE = Palette.GREY_MIDDLE;
    public static final Color GRAPH_NODE_FRAME = Palette.WHITE;
    public static final Color GRAPH_LOCKED = Palette.GREY_DARK;
    public static final Color GRAPH_LINK_SELECTED = Palette.WHITE;
    public static final Color GRAPH_LINK_STROKE = Palette.BLACK_62;
    public static final Color GRAPH_LINK_AVAILABLE = Palette.GREY;
    public static final Color GRAPH_LINK_UNLOCKED = Palette.YELLOW;
    public static final Color GRAPH_LINK_EXCLUDED = Palette.RED_DARK;

    // Tutorial
    public static final Color TUTORIAL_HINT = Palette.PINK;
    public static final Color TUTORIAL_BUTTON_ACCENT = Palette.BLUE_DARK;
    public static final Color TUTORIAL_BUTTON_COMPLETED = Palette.YELLOW_LIGHT;

    // World rendering
    public static final Color RENDER_TINT_RESET = Palette.WHITE;

    public static Color outlineColor(Color color) {
        return Palette.getOutlineColor(color);
    }

    public static Color hoverColor(Color color) {
        return Palette.getHoverColor(color);
    }

    @Getter
    protected Header header;
    protected Footer footer;

    public AbstractMenu() {
        super(new VerticalLayout());

        getRootElement()
                .setSpacing(14);
        addTopLevelModals(confirmationModal, errorModal);
    }

    public static <T extends AbstractElement<?>> BlockElement<T> getBlock(String title,
                                                                          double maxWidth,
                                                                          T content) {
        BlockElement<T> blockElement = new BlockElement<>(content)
                .setMaxWidth(maxWidth);
        blockElement.getTitleElement()
                .setTitle(title);
        return blockElement;
    }

    public static TitleElement getTitleElement(String title, double maxWidth) {
        return new TitleElement()
                .setTitle(title)
                .setMaxWidth(maxWidth);
    }

    public static VerticalLayout getBlock(AbstractElement<?> title,
                                          AbstractElement<?> content) {
        return new VerticalLayout()
                .setSpacing(8)
                .addChild(title, content);
    }

    @Override
    public void open() {
        super.open();

        if (header != null && enableStack) {
            MenuManager menuManager = MenuManager.get();
            if (needsOpenAnimation(menuManager.contains(this), isVisible())) {
                animationOpen();
            }

            menuManager.addMenu(this);
            header.setBackEnabled(menuManager.count() > 1);
        } else {
            animationOpen();
        }
    }

    /**
     * Whether the root is still showing. The enginex close animation drives the root alpha
     * down to zero and nothing but {@link #animationOpen()} raises it again, so this is what
     * separates a menu that is on screen from one that is not.
     *
     * <p>The running close counts as not showing, and not because of the alpha: part way
     * through, the alpha is still comfortably above zero while the menu is on its way out.
     * Today the alpha alone would answer the same way, because every path that starts a close
     * also takes the menu off the stack first, and a menu that is off the stack is animated
     * either way. This clause is the belt to that braces: it holds the answer true if a close
     * is ever started without removing the entry.
     */
    private boolean isVisible() {
        return !Animation.hasAnimation(getRootElement(), CLOSE_ANIMATION)
                && getRootElement().getAlpha() > 0;
    }

    @Override
    protected void animationOpen() {
        // A re-open has to cancel the close that may still be running. The engine keys clips
        // by id, so it will not stop one for the other, and the close clip writes the same
        // root alpha and scale every frame as the open one — and its onComplete tears the
        // screen back down 130ms after the player just opened it. Cancelling it costs the
        // root a visible snap from its mid-close scale, which is the better trade.
        Animation.stop(getRootElement(), CLOSE_ANIMATION);
        super.animationOpen();
    }

    /**
     * Whether opening the menu has to run the open animation.
     *
     * <p>Both of these have to hold for the animation to be skipped: the menu is already on
     * the menu stack, and its root is still faded in. Neither one on its own is enough.
     *
     * <p>The root matters because the animation is the only thing that raises that alpha
     * again. A menu whose close has already run is invisible until it plays, and the engine
     * draws the screen and the dim backdrop either way, so the player is left looking at an
     * empty panel rather than at a missing one. Stack membership matters because such a menu
     * is somewhere below the one being opened and is already showing; replaying the animation
     * on it would make the whole stack flicker. That is the case the back button hits, since
     * {@code popAndOpen} leaves the menu underneath on the stack while it opens it.
     *
     * <p>This replaces a test on the stack <em>depth</em>, which described every menu on the
     * stack rather than this one. Any entry left behind made the depth non-zero, and the
     * next unrelated menu to open then skipped its animation; if that menu had been closed
     * at some earlier point, it came up on an alpha of zero and drew nothing at all.
     * Membership is per menu, so an entry left behind cannot speak for it — which is the
     * whole point, because entries are still left behind by screens that were never on the
     * stack to begin with and so have nothing to pop when they go.
     *
     * <p>Note the deliberate asymmetry with the depth test it replaces: a menu that is not on
     * the stack animates even when another menu is on top of it, so forward navigation out
     * of the inventory now fades in where it used to appear instantly. Only the return to a
     * menu that is already showing is animation-free.
     *
     * @param onStack     whether this menu already has an entry on the menu stack
     * @param rootVisible whether this menu's root is still showing
     */
    static boolean needsOpenAnimation(boolean onStack, boolean rootVisible) {
        return !(onStack && rootVisible);
    }

    public void setHeader(String title) {
        VerticalLayout root = getRootElement();
        root.removeChild(header);
        this.header = new Header(title, this);

        header.setSizeX(root.getSizeX() - root.getInset().getX() * 2);
        root.addChild(0, header);
    }

    public void setFooter(List<String> text) {
        VerticalLayout root = getRootElement();
        root.removeChild(footer);
        this.footer = new Footer();

        footer.setSizeX(root.getSizeX() - root.getInset().getX() * 2);
        footer.setText(text);
        root.addChild(footer);
    }

}