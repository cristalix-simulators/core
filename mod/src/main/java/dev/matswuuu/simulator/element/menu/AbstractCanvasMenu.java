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
    protected final List<GuiModal> topLevelModals = new ArrayList<>();
    protected boolean enableStack = true;

    public AbstractCanvasMenu(T element) {
        super(element);
        addTopLevelModals(confirmationModal, errorModal);
    }

    @Override
    public AbstractGuiScreen addModal(int index, GuiModal modal) {
        super.addModal(index, modal);

        topLevelModals.forEach(this::removeModal);
        for (int i = 0; i < topLevelModals.size(); i++) {
            GuiModal specialModal = topLevelModals.get(i);
            super.addModal(i, specialModal);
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
