package dev.matswuuu.simulator;

public class Main {

    static void main() {
        App app = new App();
        app.init();
        Runtime.getRuntime().addShutdownHook(new Thread(app::destroy));
    }

}
