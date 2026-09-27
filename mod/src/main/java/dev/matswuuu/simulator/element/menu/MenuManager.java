package dev.matswuuu.simulator.element.menu;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.error.ErrorModal;
import dev.matswuuu.simulator.menu.payload.ShowMenuErrorPayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import lombok.Getter;

import java.util.ArrayDeque;
import java.util.Deque;

public class MenuManager {

    private static final MenuManager INSTANCE = new MenuManager();
    @Getter
    private final Deque<AbstractCanvasMenu<?>> menuStack = new ArrayDeque<>();

    public static MenuManager get() {
        return INSTANCE;
    }

    private MenuManager() {
        MessageService.registerListener(
                ShowMenuErrorPayload.class, "sim:menu-error",
                payload -> {
                    AbstractGuiScreen screen = Enginex.getCurrentScreen();
                    if (screen == null) return;

                    if (screen instanceof AbstractCanvasMenu<?>) {
                        AbstractCanvasMenu<?> menu = (AbstractCanvasMenu<?>) screen;
                        menu.raiseError(payload.getErrorMessage());
                    } else {
                        screen.getModalList().stream()
                                .filter(modal -> modal instanceof ErrorModal)
                                .map(ErrorModal.class::cast)
                                .findFirst()
                                .ifPresent(modal -> {
                                    modal.setErrorText(payload.getErrorMessage());
                                    modal.open();
                                });
                    }
                }
        );
    }

    public void addMenu(AbstractCanvasMenu<?> menu) {
        if (menuStack.peek() == menu) return;
        menuStack.push(menu);
    }

    public void popAndOpen() {
        Deque<AbstractCanvasMenu<?>> menuStack = MenuManager.get().getMenuStack();
        if (!menuStack.isEmpty()) {
            menuStack.pop();
            if (!menuStack.isEmpty()) {
                menuStack.peek().open();
            }
        }
    }

    public void clearMenuStack() {
        this.menuStack.clear();
    }

    public int count() {
        return menuStack.size();
    }

}
