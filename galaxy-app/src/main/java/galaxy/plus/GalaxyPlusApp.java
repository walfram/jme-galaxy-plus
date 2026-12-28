package galaxy.plus;

import com.jme3.app.SimpleApplication;
import com.jme3.system.AppSettings;
import galaxy.plus.menu.MainMenuViewState;

public class GalaxyPlusApp extends SimpleApplication {

    private final GalaxyPlusInitState init;

    public static void main(String[] args) {
        AppSettings settings = new AppSettings(true);
        settings.setTitle("Galaxy Plus");
        settings.setResolution(1280, 800);
        settings.setResizable(true);
        settings.setSamples(4);

        GalaxyPlusApp app = new GalaxyPlusApp(new GalaxyPlusInitState());
        app.setSettings(settings);
        app.setShowSettings(false);
        app.start();
    }

    public GalaxyPlusApp(GalaxyPlusInitState init) {
        this.init = init;
    }

    @Override
    public void simpleInitApp() {
        // lighting, no flycam, debug grid and arrows, Lemur and its style
        stateManager.attach(init);

        // displays main menu widget (container with buttons)
        // responsible for additional game options widget, loading game widget, etc.
        stateManager.attach(new MainMenuViewState());

        // GameSessionState holds current game session; the menu attaches it when a game starts

        // to come:
        // PreloadAssetsState - if anything needs preloading, this state will handle it
    }
}
