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
import galaxy.plus.snapshot.ShipDesign;
import galaxy.plus.snapshot.ShipFigures;
import galaxy.plus.snapshot.draft.DesignDraft;
import galaxy.plus.snapshot.draft.TypedName;
import galaxy.plus.widgets.TopLeftControl;
import galaxy.plus.widgets.TopRightControl;
import galaxy.plus.widgets.design.DesignActions;
import galaxy.plus.widgets.design.DesignColumnWidget;
import galaxy.plus.widgets.design.DesignListWidget;
import galaxy.ship.TechLevels;

import java.util.Optional;

/**
 * The ship designs of the player. It shows the chosen one as a ship, with its parts and how good it is.
 */
public final class DesignListState extends BaseAppState implements DesignActions {
	private final Node shipNode = new Node("design-list");
	private final Node widgets = new Node("design-list-widgets");

	private final DesignCommands designs;
	private final Views views;

	private Optional<DisplayedShip> ship = Optional.empty();
	private Optional<DesignListWidget> listWidget = Optional.empty();
	private Optional<DesignColumnWidget> designWidget = Optional.empty();
	private TechLevels levels = new TechLevels();
	private ColorRGBA colour = ColorRGBA.White;

	public DesignListState(DesignCommands designs, Views views) {
		this.designs = designs;
		this.views = views;
	}

	/**
	 * Call it before enabling this state, or while it is enabled when the designs have changed.
	 *
	 * @param techLevels the ships would be built with
	 */
	public void show(GalaxySnapshot galaxy, TechLevels techLevels) {
		levels = techLevels;
		colour = new RaceColours(galaxy.races()).of(Optional.of(galaxy.player()));
		listWidget.ifPresent(widget -> widget.show(designs.all()));
		showChosen();
	}

	/**
	 * Chooses the design with this name.
	 */
	private void mark(String name) {
		listWidget.ifPresent(widget -> widget.mark(Optional.of(name)));
		showChosen();
	}

	private void showChosen() {
		listWidget.flatMap(DesignListWidget::chosen).ifPresentOrElse(this::choose, this::showNothing);
	}

	@Override
	public void choose(ShipDesign design) {
		ship.ifPresent(node -> node.show(design.type(), colour));
		designWidget.ifPresent(widget -> {
			widget.show(design, new ShipFigures(design.type(), levels));
			widgets.attachChild(widget);
		});
	}

	private void showNothing() {
		ship.ifPresent(DisplayedShip::clear);
		designWidget.ifPresent(DesignColumnWidget::removeFromParent);
	}

	@Override
	public void copy(ShipDesign design) {
		views.showShipDesign(new DesignDraft(design.type()));
	}

	@Override
	public void remove(ShipDesign design) {
		designs.remove(design.type())
				.ifPresentOrElse(refusal -> listWidget.ifPresent(widget -> widget.tell(refusal)), views::showDesignList);
	}

	private void rename(String name) {
		listWidget.flatMap(DesignListWidget::chosen).ifPresent(design -> designs.rename(design.type(), name)
				.ifPresentOrElse(refusal -> designWidget.ifPresent(widget -> widget.tell(refusal)), () -> {
					views.showDesignList();
					mark(new TypedName(name).value());
				}));
	}

	@Override
	protected void initialize(Application app) {
		DisplayedShip displayed = new DisplayedShip(app.getAssetManager());
		shipNode.attachChild(displayed);
		ship = Optional.of(displayed);

		Camera camera = app.getCamera();
		DesignListWidget list = new DesignListWidget(this, views::showMap);
		list.addControl(new TopLeftControl(camera));
		widgets.attachChild(list);
		listWidget = Optional.of(list);

		DesignColumnWidget design = new DesignColumnWidget(this::rename);
		design.addControl(new TopRightControl(camera));
		designWidget = Optional.of(design);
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
