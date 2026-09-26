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

public abstract class AbstractMenu extends GuiScreenResize<VerticalLayout> implements TutorialMenu {

    public static final Color BACKGROUND_COLOR = Palette.GRAY_DARK_62;
    public static final ButtonColor SELECTABLE_BUTTON = ButtonColor.GRAY_62
            .withHoverColor(ButtonColor.GRAY_62.getDefaultColor())
            .withActiveColor(ButtonColor.GRAY_62.getDefaultColor())
            .withNonActiveColor(ButtonColor.GRAY_62.getDefaultColor())
            .withActiveOutlineColor(Palette.BLUE)
            .withHoverOutlineColor(Palette.BLUE_LIGHT)
            .withNonActiveOutlineColor(Palette.BLUE);

    protected final ConfirmationModal confirmationModal = new ConfirmationModal(new ConfirmationElement());
    protected final ErrorModal errorModal = new ErrorModal();
    protected final Set<KeyBind> keyBinds = new HashSet<>();
    protected final TutorialSequence tutorialSequence = new TutorialSequence(getTutorialId());
    protected final List<GuiModal> topLevelModals = new ArrayList<>();
    @Getter
    protected Header header;
    protected Footer footer;
    protected boolean enableStack = true;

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

        if (header != null && enableStack) {
            MenuManager menuManager = MenuManager.get();
            if (menuManager.count() == 0) {
                animationOpen();
            }

            menuManager.addMenu(this);
            header.setBackEnabled(menuManager.count() > 1);
        } else {
            animationOpen();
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