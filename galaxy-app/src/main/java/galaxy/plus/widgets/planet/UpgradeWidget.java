package galaxy.plus.widgets.planet;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.ships.UpgradeOffer;
import galaxy.plus.snapshot.ships.Upgrades;
import galaxy.upgrade.UpgradeTarget;

import java.util.function.Consumer;

/**
 * The tech levels of some ships, with a button for each that can be raised.
 */
public final class UpgradeWidget extends Container {
	private static final float NAME_WIDTH = 80f;
	private static final float LEVEL_WIDTH = 90f;
	private static final float COST_WIDTH = 60f;

	private final Consumer<UpgradeTarget> onUpgrade;
	private final Container table = new Container();
	private final Label note = new Label("", new ElementId("dim.label"));

	private Upgrades shown = new Upgrades();

	public UpgradeWidget(Consumer<UpgradeTarget> onUpgrade) {
		this.onUpgrade = onUpgrade;
		addChild(table);
		note.setMaxWidth(NAME_WIDTH + LEVEL_WIDTH + 2f * COST_WIDTH);
	}

	/**
	 * Does nothing if these are shown already, so it can be called in every frame.
	 */
	public void show(Upgrades next) {
		if (next.equals(shown)) {
			return;
		}
		shown = next;
		table.clearChildren();
		addTitle("Tech", 0, HAlignment.Left);
		addTitle("Level", 1, HAlignment.Left);
		addTitle("Effort", 2, HAlignment.Right);
		for (int i = 0; i < shown.offers().size(); i++) {
			addRow(shown.offers().get(i), i + 1);
		}
		removeChild(note);
		if (!shown.note().isEmpty()) {
			note.setText(shown.note());
			addChild(note);
		}
	}

	private void addTitle(String text, int column, HAlignment alignment) {
		Label title = table.addChild(new Label(text, new ElementId("dim.label")), 0, column);
		title.setTextHAlignment(alignment);
	}

	private void addRow(UpgradeOffer offer, int row) {
		widen(table.addChild(new Label(offer.name()), row, 0), NAME_WIDTH);
		widen(table.addChild(new Label(offer.level()), row, 1), LEVEL_WIDTH);
		Label cost = table.addChild(new Label(offer.cost()), row, 2);
		cost.setTextHAlignment(HAlignment.Right);
		widen(cost, COST_WIDTH);
		Button upgrade = table.addChild(new Button("Upgrade"), row, 3);
		upgrade.setEnabled(offer.isPossible());
		upgrade.addClickCommands(source -> onUpgrade.accept(offer.target()));
	}

	private void widen(Panel cell, float width) {
		cell.setPreferredSize(new Vector3f(width, cell.getPreferredSize().y, 0f));
	}
}
