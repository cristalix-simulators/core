package dev.matswuuu.simulator.base;

public final class BaseMain {

    private BaseMain() {
    }

    public static void run(BaseServiceApp app) {
        app.init();
        Runtime.getRuntime().addShutdownHook(new Thread(app::destroy));
    }
}
