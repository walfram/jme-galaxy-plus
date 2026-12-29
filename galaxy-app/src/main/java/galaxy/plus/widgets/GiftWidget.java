package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import galaxy.plus.snapshot.GiftOffer;
import galaxy.plus.snapshot.RaceSnapshot;
import galaxy.race.RaceId;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Asks the player which race gets some ships, or the whole fleet they are in.
 */
public final class GiftWidget extends Container {
	private static final float WIDTH = 300f;
	// of the buttons with races; even nine of them must fit into the window twice
	private static final int COLUMNS = 3;

	private final Consumer<RaceId> onGive;
	private final Consumer<RaceId> onGiveFleet;
	private final Runnable onKeep;

	private Optional<GiftOffer> shown = Optional.empty();

	public GiftWidget(Consumer<RaceId> onGive, Consumer<RaceId> onGiveFleet, Runnable onKeep) {
		this.onGive = onGive;
		this.onGiveFleet = onGiveFleet;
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
		addQuestion(offer.text(), offer, onGive);
		offer.fleetText().ifPresent(text -> addQuestion(text, offer, onGiveFleet));
		addChild(new Button("Keep them")).addClickCommands(source -> onKeep.run());
	}

	private void addQuestion(String text, GiftOffer offer, Consumer<RaceId> onChoose) {
		addChild(new Label(text)).setMaxWidth(WIDTH);
		Container races = addChild(new Container());
		for (int i = 0; i < offer.recipients().size(); i++) {
			RaceSnapshot race = offer.recipients().get(i);
			races.addChild(new Button(offer.label(race)), i / COLUMNS, i % COLUMNS).addClickCommands(source -> onChoose.accept(race.id()));
		}
	}
}
