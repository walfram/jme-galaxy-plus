package galaxy.plus.widgets.planet;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import galaxy.plus.snapshot.RaceSnapshot;
import galaxy.plus.snapshot.ships.GiftOffer;
import galaxy.race.RaceId;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Asks the player which race gets some ships.
 */
public final class GiftWidget extends Container {
	private static final float WIDTH = 300f;
	// of the buttons with races
	private static final int COLUMNS = 3;

	private final Consumer<RaceId> onGive;
	private final Runnable onKeep;

	private Optional<GiftOffer> shown = Optional.empty();

	public GiftWidget(Consumer<RaceId> onGive, Runnable onKeep) {
		this.onGive = onGive;
		this.onKeep = onKeep;
	}

	/**
	 * Does nothing if this is shown already.
	 */
	public void show(GiftOffer offer) {
		if (shown.filter(offer::equals).isPresent()) {
			return;
		}
		shown = Optional.of(offer);
		clearChildren();
		addChild(new Label(offer.text())).setMaxWidth(WIDTH);
		Container races = addChild(new Container());
		for (int i = 0; i < offer.recipients().size(); i++) {
			RaceSnapshot race = offer.recipients().get(i);
			races.addChild(new Button(offer.label(race)), i / COLUMNS, i % COLUMNS).addClickCommands(source -> onGive.accept(race.id()));
		}
		addChild(new Button("Keep them")).addClickCommands(source -> onKeep.run());
	}
}
