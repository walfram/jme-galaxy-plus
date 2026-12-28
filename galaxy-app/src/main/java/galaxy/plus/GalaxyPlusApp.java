package galaxy.plus;

import com.jme3.app.SimpleApplication;

public class GalaxyPlusApp extends SimpleApplication {

    public static void main(String[] args) {
        GalaxyPlusApp app = new GalaxyPlusApp();
        app.start();
    }

    @Override
    public void simpleInitApp() {
        // should manage lighting, detaching flycam, debug grid and arrows, attaching lemur state, selecting lemur style
        // some of these actions are direct, others are attaching additional states
        stateManager.attach(new GalaxyPlusInitState());

        // displays main menu widget (container with buttons)
        // responsible for additional game options widget, loading game widget, etc.
        stateManager.attach(new MainMenuViewState());

        // if anything needs preloading, this state will handle it
        stateManager.attach(new PreloadAssetsState());

        // this state will hold current game session
        stateManager.attach(new GameSessionState());
    }
}
