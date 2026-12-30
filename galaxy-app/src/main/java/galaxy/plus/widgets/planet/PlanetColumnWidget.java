package galaxy.plus.widgets.planet;

import com.simsilica.lemur.Container;
import com.simsilica.lemur.Panel;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.PlanetRoutes;
import galaxy.plus.snapshot.ProductionChoices;

import java.util.List;
import java.util.Optional;

/**
 * What is known about a planet. If the player decides about it, what it can make is below, or its cargo routes. There
 * isn't enough room for both, so the player switches between them.
 */
public final class PlanetColumnWidget extends Container {
	private final PlanetWidget planet;
	private final ProductionWidget production;
	private final RoutesWidget routes;

	// production or routes
	private Panel open;

	public PlanetColumnWidget(PlanetOrders player) {
		planet = addChild(new PlanetWidget(player));
		production = new ProductionWidget(player::produce, this::openRoutes);
		routes = new RoutesWidget(player, this::openProduction);
		open = production;
	}

	/**
	 * @param choices empty if the planet doesn't take the player's orders
	 */
	public void show(PlanetFacts facts, Optional<ProductionChoices> choices, PlanetRoutes lines) {
		planet.show(facts, choices.isPresent());
		choices.ifPresent(production::show);
		routes.show(lines);
		List.of(production, routes).forEach(this::removeChild);
		if (choices.isPresent()) {
			addChild(open);
		}
	}

	private void openRoutes() {
		open(routes);
	}

	private void openProduction() {
		open(production);
	}

	private void open(Panel next) {
		removeChild(open);
		open = next;
		addChild(open);
	}

	/**
	 * Why the planet can't have its new name, or what else the game refused.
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
}
