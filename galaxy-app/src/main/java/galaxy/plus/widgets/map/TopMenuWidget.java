package galaxy.plus.widgets.map;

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
import galaxy.plus.widgets.HoverListener;
import galaxy.plus.widgets.IconButton;
import galaxy.plus.widgets.IconImage;

import java.util.Optional;

/**
 * The bar over the map: what the player can open on the left, the turn on the right. The name of an icon, or
 * the order that would be undone, appears while the mouse is over the button. Design icons are disabled when the player
 * can't give orders.
 */
public final class TopMenuWidget extends Container {
	private final AssetManager assets;
	private final Container icons;
	private final Label hint = new Label("", new ElementId("dim.label"));
	private final IconButton design;
	private final IconButton designs;
	private final Label turn;
	private final Button undo;
	private final Button endTurn;

	private String undoHint = "";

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
		add("Hand", "Diplomacy").addClickCommands(source -> player.switchDiplomacy());
		add("Telescope", "Sciences").addClickCommands(source -> player.switchSciences());
		icons.addChild(hint);

		turn = addChild(new Label(""));
		undo = addChild(new Button("Undo"));
		undo.addClickCommands(source -> player.undo());
		undo.addMouseListener(new HoverListener(() -> hint.setText(undoHint), () -> hint.setText("")));
		undo.setEnabled(false);
		endTurn = addChild(new Button("End turn"));
		endTurn.addClickCommands(source -> player.endTurn());
	}

	public void show(GalaxySnapshot galaxy) {
		turn.setText((galaxy.isOver() ? "Game over in turn %d" : "Turn %d").formatted(galaxy.turn()));
		endTurn.setEnabled(!galaxy.isOver());
		design.setEnabled(galaxy.takesOrders());
		designs.setEnabled(galaxy.takesOrders());
	}

	/**
	 * @param last what the last order of this turn did, or empty if there is none to take back
	 */
	public void offerUndo(Optional<String> last) {
		// it is probably shown now, because the player has just clicked on the button
		String before = undoHint;
		undoHint = last.map("Undo %s"::formatted).orElse("");
		if (!before.isEmpty() && hint.getText().equals(before)) {
			hint.setText(undoHint);
		}
		undo.setEnabled(last.isPresent());
	}

	private IconButton add(String icon, String name) {
		IconButton button = icons.addChild(new IconButton(new IconImage(icon), assets));
		button.onHover(() -> hint.setText(name), () -> hint.setText(""));
		return button;
	}
}
