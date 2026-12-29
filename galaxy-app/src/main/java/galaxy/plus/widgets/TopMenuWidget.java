package galaxy.plus.widgets;

import com.jme3.asset.AssetManager;
import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.FillMode;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.component.SpringGridLayout;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.GalaxySnapshot;

/**
 * The bar over the map: what the player can open on the left, the turn on the right. The name of an icon appears while
 * the mouse is over it. Design icons are disabled when the player
 * can't give orders.
 */
public final class TopMenuWidget extends Container {
	private final AssetManager assets;
	private final Container icons;
	private final Label hint = new Label("", new ElementId("dim.label"));
	private final IconButton design;
	private final IconButton designs;
	private final Label turn;
	private final Button endTurn;

	public TopMenuWidget(AssetManager assets, MenuActions player) {
		super(new SpringGridLayout(Axis.X, Axis.Y, FillMode.First, FillMode.Even), new ElementId("bar.container"));
		this.assets = assets;
		// clicks beside the buttons are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);

		icons = addChild(new Container(new SpringGridLayout(Axis.X, Axis.Y, FillMode.Last, FillMode.Even)));
		add("Planet", "Planet list").addClickCommands(source -> player.switchPlanetList());
		design = add("Wrench", "Create ship design");
		design.addClickCommands(source -> player.createShipDesign());
		designs = add("Book", "Ship designs");
		designs.addClickCommands(source -> player.showShipDesigns());
		add("SpaceShip_Flight", "Ship groups").addClickCommands(source -> player.switchShipGroupList());
		add("Transmitter", "Report of the last turn").addClickCommands(source -> player.switchReport());
		icons.addChild(hint);

		turn = addChild(new Label(""));
		endTurn = addChild(new Button("End turn"));
		endTurn.addClickCommands(source -> player.endTurn());
	}

	public void show(GalaxySnapshot galaxy) {
		turn.setText((galaxy.isOver() ? "Game over in turn %d" : "Turn %d").formatted(galaxy.turn()));
		endTurn.setEnabled(!galaxy.isOver());
		design.setEnabled(galaxy.takesOrders());
		designs.setEnabled(galaxy.takesOrders());
	}

	private IconButton add(String icon, String name) {
		IconButton button = icons.addChild(new IconButton(new IconImage(icon), assets));
		button.onHover(() -> hint.setText(name), () -> hint.setText(""));
		return button;
	}
}
