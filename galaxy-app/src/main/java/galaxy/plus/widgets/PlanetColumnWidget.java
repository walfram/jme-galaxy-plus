package galaxy.plus.widgets;

import com.simsilica.lemur.Container;
import galaxy.Product;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.ProductionChoices;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * What is known about a planet, and below it what it can make, if the player decides that.
 */
public final class PlanetColumnWidget extends Container {
	private final PlanetWidget planet;
	private final ProductionWidget production;

	public PlanetColumnWidget(Consumer<String> onRename, Runnable onUndo, Runnable onBack, Consumer<Product> onChoose) {
		planet = addChild(new PlanetWidget(onRename, onUndo, onBack));
		production = new ProductionWidget(onChoose);
	}

	public void show(PlanetFacts facts, Optional<ProductionChoices> choices) {
		planet.show(facts, choices.isPresent());
		choices.ifPresentOrElse(this::offer, () -> removeChild(production));
	}

	/**
	 * Why the planet can't have its new name.
	 */
	public void tell(String text) {
		planet.tell(text);
	}

	/**
	 * @param last what the last order of this turn did, or empty if there is none to take back
	 */
	public void offerUndo(Optional<String> last) {
		planet.offerUndo(last);
	}

	private void offer(ProductionChoices choices) {
		production.show(choices);
		if (!hasChild(production)) {
			addChild(production);
		}
	}
}
