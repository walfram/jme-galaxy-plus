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

	public PlanetColumnWidget(Runnable onBack, Consumer<Product> onChoose) {
		planet = addChild(new PlanetWidget(onBack));
		production = new ProductionWidget(onChoose);
	}

	public void show(PlanetFacts facts, Optional<ProductionChoices> choices) {
		planet.show(facts);
		choices.ifPresentOrElse(this::offer, () -> removeChild(production));
	}

	private void offer(ProductionChoices choices) {
		production.show(choices);
		if (!hasChild(production)) {
			addChild(production);
		}
	}
}
