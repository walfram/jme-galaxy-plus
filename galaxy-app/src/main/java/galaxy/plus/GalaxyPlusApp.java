package galaxy.plus;

import com.jme3.app.SimpleApplication;
import com.jme3.system.AppSettings;
import galaxy.plus.menu.MainMenuViewState;
import galaxy.plus.saving.SaveFile;
import galaxy.plus.saving.SaveSlot;

import java.nio.file.Path;

public class GalaxyPlusApp extends SimpleApplication {

    private final GalaxyPlusInitState init;
    private final SaveSlot slot;

    public static void main(String[] args) {
        AppSettings settings = new AppSettings(true);
        settings.setTitle("Galaxy Plus");
        settings.setResolution(1280, 800);
        settings.setResizable(true);
        settings.setSamples(4);

        SaveSlot slot = new SaveFile(Path.of(System.getProperty("user.home"), ".galaxy-plus"), "game");
        GalaxyPlusApp app = new GalaxyPlusApp(new GalaxyPlusInitState(), slot);
        app.setSettings(settings);
        app.setShowSettings(false);
        app.start();
    }

    /**
     * @param slot keeps the game that can be continued
     */
    public GalaxyPlusApp(GalaxyPlusInitState init, SaveSlot slot) {
        this.init = init;
        this.slot = slot;
    }

    @Override
    public void simpleInitApp() {
        // lighting, no flycam, debug grid and arrows, Lemur and its style
        stateManager.attach(init);

        // displays main menu widget (container with buttons)
        // responsible for additional game options widget, loading game widget, etc.
        stateManager.attach(new MainMenuViewState(slot));

        // GameSessionState holds current game session; the menu attaches it when a game starts

        // to come:
        // PreloadAssetsState - if anything needs preloading, this state will handle it
    }
}
