package dev.matswuuu.simulator.element.menu;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.error.ErrorModal;
import dev.matswuuu.simulator.menu.payload.ShowMenuErrorPayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;

import java.util.ArrayDeque;
import java.util.Deque;

public class MenuManager {

    private static final MenuManager INSTANCE = new MenuManager();
    private final Deque<AbstractCanvasMenu<?>> menuStack = new ArrayDeque<>();
    /**
     * How many menu opens are in flight right now. The engine closes the outgoing screen
     * from inside {@code AbstractGuiScreen#open}, so a close callback cannot tell "this menu
     * is being replaced by the one that is opening" from "this menu is closing" — both
     * arrive as the same call. A close seen while an open is in flight is a replacement and
     * keeps its entry, which is what makes the back button work; any other close gives its
     * entry back, so the stack stops describing menus that are no longer up. It cannot
     * recognise the delayed tail of a close animation, though: that lands long after the
     * open that preceded it has finished, and is indistinguishable here from a real one.
     *
     * <p>The whole discriminator leans on {@code displayScreen} running the outgoing screen's
     * close handler synchronously, inside the call the bracket spans. Vanilla does that, and
     * so does clientapi 3.3.1 on 1.8.9; if a future client ever deferred it, every
     * replacement would be misread as a real close and the back button would stop working
     * everywhere, silently.
     */
    private int openingDepth;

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

    /**
     * Brackets the call that makes the engine close the outgoing screen, so that the close
     * landing inside it is recognised as a replacement rather than a real close. Paired with
     * {@link #endOpen()}; the callers are in {@code AbstractCanvasMenu#open}.
     */
    void beginOpen() {
        openingDepth++;
    }

    void endOpen() {
        openingDepth--;
    }

    /**
     * Whether a menu open is in flight, i.e. whether a screen close arriving right now is
     * the outgoing menu being replaced rather than a menu really going away.
     */
    public boolean isOpening() {
        return openingDepth > 0;
    }

    public void addMenu(AbstractCanvasMenu<?> menu) {
        if (menuStack.peek() == menu) return;
        // A menu that is already further down the stack is being re-opened, not chained
        // onto. Two entries for one menu would make count() overstate how far back the
        // player can go, and close() would only ever take one of them off, leaving the other
        // behind as a back target for a menu that is gone.
        menuStack.remove(menu);
        menuStack.push(menu);
    }

    public boolean contains(AbstractCanvasMenu<?> menu) {
        return menuStack.contains(menu);
    }

    public boolean remove(AbstractCanvasMenu<?> menu) {
        return menuStack.remove(menu);
    }

    /**
     * Opens the menu below the current one. It pops first, but the menu it then opens is the
     * one underneath, which is still on the stack — that is what lets {@code AbstractMenu} tell
     * a return from the stack from a fresh open and leave the animation off on the way back.
     */
    public void popAndOpen() {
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
