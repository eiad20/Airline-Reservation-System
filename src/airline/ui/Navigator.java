package airline.ui;

import java.util.function.Consumer;

// Screens are changed only through Navigator.goTo(). MainFrame sets the handler.
public final class Navigator {

    private static Consumer<Screen> handler = s -> { };
    private static Screen current;

    private Navigator() { }

    // MainFrame calls this once.
    public static void install(Consumer<Screen> screenHandler) {
        handler = screenHandler == null ? s -> { } : screenHandler;
    }

    public static void goTo(Screen screen) {
        if (screen == null) return;
        current = screen;
        handler.accept(screen);
    }

    public static Screen current() { return current; }
}
