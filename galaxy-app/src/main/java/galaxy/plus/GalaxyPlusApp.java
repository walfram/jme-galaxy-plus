package galaxy.plus;

import com.jme3.app.SimpleApplication;
import com.jme3.system.AppSettings;
import galaxy.plus.menu.MainMenuViewState;
import galaxy.plus.saving.SaveFile;
import galaxy.plus.saving.SaveSlot;
import galaxy.plus.settings.SettingsFile;
import galaxy.plus.settings.SettingsState;

import java.nio.file.Path;

public class GalaxyPlusApp extends SimpleApplication {

    private final GalaxyPlusInitState init;
    private final SaveSlot slot;
    private final SettingsFile playerSettings;

    public static void main(String[] args) {
        AppSettings settings = new AppSettings(true);
        settings.setTitle("Galaxy Plus");
        settings.setResolution(1280, 800);
        settings.setResizable(true);
        settings.setSamples(4);

        Path folder = Path.of(System.getProperty("user.home"), ".galaxy-plus");
        SaveSlot slot = new SaveFile(folder, "game");
        GalaxyPlusApp app = new GalaxyPlusApp(new GalaxyPlusInitState(), slot, new SettingsFile(folder.resolve("settings.json")));
        app.setSettings(settings);
        app.setShowSettings(false);
        app.start();
    }

    /**
     * @param slot           keeps the game that can be continued
     * @param playerSettings what the player has chosen in the main menu
     */
    public GalaxyPlusApp(GalaxyPlusInitState init, SaveSlot slot, SettingsFile playerSettings) {
        this.init = init;
        this.slot = slot;
        this.playerSettings = playerSettings;
    }

    @Override
    public void simpleInitApp() {
        // lighting, no flycam, debug grid and arrows, Lemur and its style
        stateManager.attach(init);

        // theme, and whether the grid and the statistics are visible
        stateManager.attach(new SettingsState(playerSettings));

        // displays main menu widget (container with buttons)
        // responsible for additional game options widget, loading game widget, etc.
        stateManager.attach(new MainMenuViewState(slot));

        // GameSessionState holds current game session; the menu attaches it when a game starts

        // to come:
        // PreloadAssetsState - if anything needs preloading, this state will handle it
    }
}
