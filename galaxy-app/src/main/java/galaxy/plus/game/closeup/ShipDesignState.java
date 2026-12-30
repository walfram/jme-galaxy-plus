package galaxy.plus.game.closeup;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import galaxy.plus.game.command.DesignCommands;
import galaxy.plus.game.command.Views;
import galaxy.plus.scene.DisplayedShip;
import galaxy.plus.scene.RaceColours;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.ShipFigures;
import galaxy.plus.snapshot.draft.DesignDraft;
import galaxy.plus.widgets.TopLeftControl;
import galaxy.plus.widgets.TopRightControl;
import galaxy.plus.widgets.design.ShipDesignWidget;
import galaxy.plus.widgets.design.ShipFiguresWidget;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

import java.util.Optional;

/**
 * Where the player designs a ship. It shows the ship and how good it is, and both follow every change at once. The
 * design stays as the player left it until they come back.
 */
public final class ShipDesignState extends BaseAppState {
	private final Node shipNode = new Node("ship-design");
	private final Node widgets = new Node("ship-design-widgets");

	private final DesignCommands designs;
	private final Views views;

	private Optional<DisplayedShip> ship = Optional.empty();
	private Optional<ShipDesignWidget> designWidget = Optional.empty();
	private Optional<ShipFiguresWidget> figuresWidget = Optional.empty();
	private Optional<DesignDraft> shown = Optional.empty();
	private TechLevels levels = new TechLevels();
	private ColorRGBA colour = ColorRGBA.White;

	public ShipDesignState(DesignCommands designs, Views views) {
		this.designs = designs;
		this.views = views;
	}

	/**
	 * Call it before enabling this state.
	 *
	 * @param techLevels the ship is built with
	 */
	public void show(GalaxySnapshot galaxy, TechLevels techLevels) {
		levels = techLevels;
		colour = new RaceColours(galaxy.races()).of(Optional.of(galaxy.player()));
		shown = Optional.empty();
	}

	/**
	 * Replaces what the player was working on.
	 */
	public void start(DesignDraft draft) {
		designWidget.ifPresent(widget -> widget.show(draft));
	}

	@Override
	public void update(float tpf) {
		designWidget.map(ShipDesignWidget::draft).filter(draft -> shown.filter(draft::equals).isEmpty()).ifPresent(this::show);
	}

	private void show(DesignDraft draft) {
		shown = Optional.of(draft);
		ShipType design = draft.design();
		ship.ifPresent(node -> node.show(design, colour));

		figuresWidget.ifPresent(widget -> widget.show(new ShipFigures(design, levels)));
		designWidget.ifPresent(widget -> widget.tell(draft.problem().orElse(""), draft.problem().isEmpty()));
	}

	private void save() {
		designWidget.ifPresent(widget -> {
			ShipType design = widget.draft().design();
			String answer = designs.define(design).orElse("%s is saved".formatted(design.name()));
			widget.tell(answer, true);
		});
	}

	@Override
	protected void initialize(Application app) {
		DisplayedShip displayed = new DisplayedShip(app.getAssetManager());
		shipNode.attachChild(displayed);
		ship = Optional.of(displayed);

		Camera camera = app.getCamera();
		ShipDesignWidget design = new ShipDesignWidget(new DesignDraft(), this::save, views::showMap);
		design.addControl(new TopRightControl(camera));
		ShipFiguresWidget figures = new ShipFiguresWidget();
		figures.addControl(new TopLeftControl(camera));
		widgets.attachChild(design);
		widgets.attachChild(figures);
		designWidget = Optional.of(design);
		figuresWidget = Optional.of(figures);
	}

	@Override
	protected void onEnable() {
		SimpleApplication app = (SimpleApplication) getApplication();
		app.getRootNode().attachChild(shipNode);
		app.getGuiNode().attachChild(widgets);
	}

	@Override
	protected void onDisable() {
		shipNode.removeFromParent();
		widgets.removeFromParent();
	}

	@Override
	protected void cleanup(Application app) {
		shipNode.detachAllChildren();
		widgets.detachAllChildren();
	}
}
