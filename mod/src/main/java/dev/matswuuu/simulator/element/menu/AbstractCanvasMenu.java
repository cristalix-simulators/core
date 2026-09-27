package dev.matswuuu.simulator.element.menu;

import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.error.ErrorModal;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.matswuuu.simulator.tutorial.TutorialMenu;
import dev.matswuuu.simulator.tutorial.TutorialModal;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.screen.type.GuiModal;
import gg.cristalix.enginex.element.screen.type.GuiScreenResize;
import gg.cristalix.enginex.manager.InteractionManager;
import org.lwjgl.input.Keyboard;

import java.util.*;
import java.util.function.Consumer;

public abstract class AbstractCanvasMenu<
        T extends AbstractElement<T>> extends GuiScreenResize<T> implements TutorialMenu {

    protected final ConfirmationModal confirmationModal = new ConfirmationModal(new ConfirmationElement());
    protected final ErrorModal errorModal = new ErrorModal();
    protected final Set<KeyBind> keyBinds = new HashSet<>();
    protected final TutorialSequence tutorialSequence = new TutorialSequence(getTutorialId());
    /**
     * Modals that always sit in front of everything else a menu opens, in the order they
     * were registered. A set, not a list: each one is re-inserted on every add, so the same
     * instance registered twice must be inserted once, or the second insert is skipped by
     * the engine (see {@link #addModal(int, GuiModal)}).
     */
    protected final LinkedHashSet<GuiModal> topLevelModals = new LinkedHashSet<>();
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

    @Override
    public TutorialSequence getTutorialSequence() {
        return tutorialSequence;
    }

    @Override
    public void init() {
        TutorialMenu.super.init();
        addModals(new TutorialModal());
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
        super.open();

        errorModal.closeInstant();

        if (tryOpenTutorial()) {
            tutorialSequence.next();
        }
    }

    @Override
    public void close() {
        if (enableStack) {
            MenuManager.get().getMenuStack().remove(this);
        }
        close(false);
    }

    public void close(boolean fromQueue) {
        if (fromQueue) {
            super.close();
        } else if (!Animation.hasAnimation(getRootElement(), "close_animation")) {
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
