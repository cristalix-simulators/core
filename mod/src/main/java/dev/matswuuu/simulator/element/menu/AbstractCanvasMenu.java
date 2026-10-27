package dev.matswuuu.simulator.element.menu;

import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.error.ErrorModal;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.matswuuu.simulator.tutorial.TutorialMenu;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.screen.type.GuiModal;
import gg.cristalix.enginex.element.screen.type.GuiScreenResize;
import gg.cristalix.enginex.manager.InteractionManager;
import lombok.Getter;
import org.lwjgl.input.Keyboard;

import java.util.*;
import java.util.function.Consumer;

public abstract class AbstractCanvasMenu<
        T extends AbstractElement<T>> extends GuiScreenResize<T> implements TutorialMenu {

    /**
     * The clip id {@code GuiScreenResize#animationClose} registers its close animation under
     * (enginex 5.17.6; the engine exposes no accessor for it, hence the literal). If a future
     * enginex renames it, both the guard in {@link #close(boolean)} and the stop in
     * {@code AbstractMenu#animationOpen} degrade silently — the guard stops deduplicating and
     * the stop becomes a no-op — and the menu reverts to opening invisible.
     */
    protected static final String CLOSE_ANIMATION = "close_animation";

    protected final ConfirmationModal confirmationModal = new ConfirmationModal(new ConfirmationElement());
    protected final ErrorModal errorModal = new ErrorModal();
    protected final Set<KeyBind> keyBinds = new HashSet<>();
    /**
     * Modals that always sit in front of everything else a menu opens, in the order they
     * were registered. A set, not a list: each one is re-inserted on every add, so the same
     * instance registered twice must be inserted once, or the second insert is skipped by
     * the engine (see {@link #addModal(int, GuiModal)}).
     */
    protected final LinkedHashSet<GuiModal> topLevelModals = new LinkedHashSet<>();

    protected final Set<TutorialSequence> tutorials = new HashSet<>();
    @Getter
    protected TutorialSequence infoSequence;

    protected boolean enableStack = true;

    public AbstractCanvasMenu(T element) {
        super(element);
        addTopLevelModals(confirmationModal, errorModal);
    }

    /**
     * Adds a modal and keeps the top-level ones in front of it, in their declared order.
     *
     * <p>The index is deliberately ignored. The top-level modals are pulled out and put
     * back on every call, so an index the caller picked is relative to a list that no
     * longer exists by the time anything is inserted; everything is inserted at 0 instead,
     * the one index that is always in range, with the top-levels re-inserted in reverse so
     * they end up in front in order. A forward loop over the set with {@code addModal(i, …)}
     * cannot do this: enginex's {@code addChild(index, element)} silently skips an element
     * that is already a child, so the index counter drifts ahead of the list and
     * {@code ArrayList.add} throws once it passes the end.
     */
    @Override
    public AbstractGuiScreen addModal(int index, GuiModal modal) {
        topLevelModals.forEach(this::removeModal);

        if (!topLevelModals.contains(modal)) {
            super.addModal(0, modal);
        }
        GuiModal[] ordered = topLevelModals.toArray(new GuiModal[0]);
        for (int i = ordered.length - 1; i >= 0; i--) {
            super.addModal(0, ordered[i]);
        }
        return this;
    }

    protected void addModals(GuiModal... modals) {
        for (GuiModal modal : modals) {
            addModal(modal);
        }
    }

    protected void addTopLevelModals(GuiModal... modals) {
        topLevelModals.addAll(Arrays.asList(modals));
        addModals(modals);
    }

    protected void setCloseKeys(KeyBind... keyBinds) {
        this.keyBinds.addAll(Arrays.asList(keyBinds));
    }

    public void setInfoSequence(TutorialSequence tutorialSequence) {
        this.infoSequence = tutorialSequence;
        addTutorialButton(tutorialSequence);
    }

    public void addTutorialSequence(TutorialSequence tutorialSequence) {
        tutorials.add(tutorialSequence);
    }

    /**
     * Whether an unread info sequence may start on its own when the menu opens. Menus that can be
     * opened with nothing to point at override this; the default keeps every other menu unchanged.
     */
    protected boolean canAutoPlayTutorial() {
        return true;
    }

    @Override
    public Set<TutorialSequence> getTutorials() {
        return tutorials;
    }

    @Override
    public void keyTyped(Screen screen, char c, int code) {
        if (code == Keyboard.KEY_ESCAPE) {
            MenuManager.get().clearMenuStack();
        }
        if (!isPlayerCloseDisabled()) {
            for (KeyBind keyBind : keyBinds) {
                if (keyBind.getKeyBinding().getKeyCode() == code) {
                    close();
                    return;
                }
            }
        }
        super.keyTyped(screen, c, code);
    }

    @Override
    public boolean mouseClick(InteractionManager interactionManager, int mouse) {
        onMouseClick();
        return super.mouseClick(interactionManager, mouse);
    }

    @Override
    public void open() {
        MenuManager menuManager = MenuManager.get();
        // Brackets the displayScreen call the engine makes from inside open(), so that the
        // outgoing screen's close callback can tell it is being replaced rather than closed.
        menuManager.beginOpen();
        try {
            super.open();
        } finally {
            menuManager.endOpen();
        }

        errorModal.closeInstant();

        if (infoSequence != null && canAutoPlayTutorial() && tryOpenTutorial(infoSequence)) {
            infoSequence.restart();
        }
    }

    @Override
    public void close(Screen screen) {
        // The engine runs this for every screen that goes away, including the one it closes
        // on its way to putting another menu on screen. Only that second case keeps the
        // entry: a menu opened on top of another has to leave the one underneath reachable
        // with the back button. Every other close is a real one, and used to leave its entry
        // behind — a stack that only ever grew, so count() drifted further from the truth
        // the longer a session ran.
        if (enableStack && !MenuManager.get().isOpening()) {
            MenuManager.get().remove(this);
        }
        super.close(screen);
    }

    @Override
    public void close() {
        if (enableStack) {
            MenuManager.get().remove(this);
        }
        close(false);
    }

    public void close(boolean fromQueue) {
        if (fromQueue) {
            super.close();
        } else if (!Animation.hasAnimation(getRootElement(), CLOSE_ANIMATION)) {
            animationClose();
        }
    }

    public void confirm(String message, Consumer<Boolean> callback) {
        ConfirmationElement confirmationElement = confirmationModal.getElement();
        confirmationElement.setMessage(message);
        confirmationElement.setOnClick(callback);
        confirmationModal.open();
    }

    public void raiseError(String errorText) {
        errorModal.setErrorText(errorText);
        errorModal.open();
    }

}
