package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Product;
import galaxy.Production;
import galaxy.context.GameContext;
import galaxy.production.AvailableProducts;
import galaxy.production.PlanetFactory;

import java.util.List;
import java.util.Optional;

/**
 * What a planet can make, and what it is making.
 *
 * @param current empty if it makes nothing
 */
public record ProductionChoices(List<PlanetOutput> outputs, Optional<Product> current) {

	public ProductionChoices {
		outputs = List.copyOf(outputs);
	}

	/**
	 * Of a planet that belongs to a race.
	 */
	public ProductionChoices(GameContext game, Planet planet) {
		this(game.productions().atPlanet(planet), new PlanetFactory(planet, game.shipGroups()),
				planet.owner().map(owner -> new AvailableProducts(owner).all()).orElse(List.of()));
	}

	private ProductionChoices(Optional<Production> running, PlanetFactory factory, List<Product> products) {
		this(
				products.stream()
						// the running one may have an unfinished ship, which a new one doesn't
						.map(product -> running.filter(production -> production.product().equals(product)).orElseGet(() -> factory.productionOf(product)))
						.map(PlanetOutput::new)
						.toList(),
				running.map(Production::product)
		);
	}

	/**
	 * Where the current one is among the outputs, counted from 0.
	 */
	public Optional<Integer> position() {
		return current.map(outputs.stream().map(PlanetOutput::product).toList()::indexOf).filter(index -> index >= 0);
	}
}
