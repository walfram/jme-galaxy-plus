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

/**
 * The bar over the map: what the player can open on the left, the turn on the right. The name of an icon appears while
 * the mouse is over it. There is nothing to open yet, so all icons are disabled.
 */
public final class TopMenuWidget extends Container {
	private final AssetManager assets;
	private final Container icons;
	private final Label hint = new Label("", new ElementId("dim.label"));
	private final Label turn;
	private final Button endTurn;

	public TopMenuWidget(AssetManager assets, Runnable onEndTurn) {
		super(new SpringGridLayout(Axis.X, Axis.Y, FillMode.First, FillMode.Even), new ElementId("bar.container"));
		this.assets = assets;
		// clicks beside the buttons are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);

		icons = addChild(new Container(new SpringGridLayout(Axis.X, Axis.Y, FillMode.Last, FillMode.Even)));
		add("Planet", "Planet list").setEnabled(false);
		add("Wrench", "Create ship design").setEnabled(false);
		add("Book", "Ship designs").setEnabled(false);
		add("SpaceShip_Flight", "Ship groups").setEnabled(false);
		add("Resource", "Active productions").setEnabled(false);
		icons.addChild(hint);

		turn = addChild(new Label(""));
		endTurn = addChild(new Button("End turn"));
		endTurn.addClickCommands(source -> onEndTurn.run());
	}

	public void show(int turnNumber, boolean isOver) {
		turn.setText((isOver ? "Game over in turn %d" : "Turn %d").formatted(turnNumber));
		endTurn.setEnabled(!isOver);
	}

	private IconButton add(String icon, String name) {
		IconButton button = icons.addChild(new IconButton(new IconImage(icon), assets));
		button.onHover(() -> hint.setText(name), () -> hint.setText(""));
		return button;
	}
}
