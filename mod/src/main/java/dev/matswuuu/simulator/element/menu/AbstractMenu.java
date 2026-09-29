package dev.matswuuu.simulator.element.menu;

import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.error.ErrorModal;
import dev.matswuuu.simulator.element.header.Footer;
import dev.matswuuu.simulator.element.header.Header;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.matswuuu.simulator.tutorial.TutorialMenu;
import dev.matswuuu.simulator.tutorial.TutorialModal;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.screen.type.GuiModal;
import gg.cristalix.enginex.element.screen.type.GuiScreenResize;
import gg.cristalix.enginex.manager.InteractionManager;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import org.lwjgl.input.Keyboard;

import java.util.*;
import java.util.function.Consumer;

public abstract class AbstractMenu extends AbstractCanvasMenu<VerticalLayout> implements TutorialMenu {

    public static final Color BACKGROUND_COLOR = Palette.GRAY_DARK_62;
    public static final ButtonColor SELECTABLE_BUTTON = ButtonColor.GRAY_62
            .withHoverColor(ButtonColor.GRAY_62.getDefaultColor())
            .withActiveColor(ButtonColor.GRAY_62.getDefaultColor())
            .withNonActiveColor(ButtonColor.GRAY_62.getDefaultColor())
            .withActiveOutlineColor(Palette.BLUE)
            .withHoverOutlineColor(Palette.BLUE_LIGHT)
            .withNonActiveOutlineColor(Palette.BLUE);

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