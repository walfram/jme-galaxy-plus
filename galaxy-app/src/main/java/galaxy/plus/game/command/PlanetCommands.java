package galaxy.plus.game.command;

import galaxy.Planet;
import galaxy.Product;
import galaxy.Production;
import galaxy.order.CancelRoute;
import galaxy.order.NamePlanet;
import galaxy.order.SetRoute;
import galaxy.order.StartProduction;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.Freight;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.ProductionChoices;
import galaxy.plus.snapshot.RoutePlan;
import galaxy.plus.snapshot.draft.TypedName;
import galaxy.production.PlanetFactory;

import java.util.Optional;

/**
 * Turns what the player wants of their planets into orders.
 */
public final class PlanetCommands {
	private final PlayerTurn turn;

	public PlanetCommands(PlayerTurn turn) {
		this.turn = turn;
	}

	/**
	 * What a planet can make, or empty if the player can't give orders to it.
	 *
	 * @param galaxy as it is now
	 */
	public Optional<ProductionChoices> choices(GalaxySnapshot galaxy, PlanetId id) {
		return galaxy.takesOrders() && galaxy.planet(id).belongsTo(turn.race().raceId())
				? Optional.of(new ProductionChoices(turn.game(), planet(id)))
				: Optional.empty();
	}

	/**
	 * Lets a planet make something else, from the next turn on. An unfinished ship is taken apart, so nothing happens if
	 * the planet makes this already.
	 *
	 * @return whether it makes something else now
	 * @throws IllegalStateException if the player can't give orders to this planet
	 */
	public boolean produce(PlanetId id, Product product) {
		Planet planet = planet(id);
		if (turn.game().productions().atPlanet(planet).map(Production::product).filter(product::equals).isPresent()) {
			return false;
		}
		turn.perform("production of planet " + planet.name(),
				() -> new StartProduction(turn.race(), planet, new PlanetFactory(planet, turn.game().shipGroups()).productionOf(product)));
		return true;
	}

	/**
	 * Gives a planet another name.
	 *
	 * @return why it can't have this name, or empty if it can
	 */
	public Optional<String> rename(PlanetId id, String name) {
		TypedName typed = new TypedName(name);
		return typed.problem().or(() -> turn.give("renaming planet " + typed.value(), () -> new NamePlanet(turn.race(), planet(id), typed.value())));
	}

	/**
	 * Where a cargo route of a planet could go.
	 */
	public Mission route(PlanetId source, Freight freight) {
		return new RoutePlan(turn.game(), turn.race(), planet(source), freight).mission();
	}

	/**
	 * Lets ships take goods from a planet to another one every turn.
	 *
	 * @return why it can't be, or empty if it can
	 */
	public Optional<String> setRoute(PlanetId source, Freight freight, PlanetId destination) {
		return source.equals(destination)
				? Optional.of("Choose another planet, because the route starts here")
				: turn.give("route: " + freight.label(), () -> new SetRoute(turn.race(), planet(source), freight.cargo(), planet(destination)));
	}

	/**
	 * Ends a cargo route. Ships on their way go on.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> endRoute(PlanetId source, Freight freight) {
		return turn.give("ending route: " + freight.label(), () -> new CancelRoute(turn.race(), planet(source), freight.cargo()));
	}

	private Planet planet(PlanetId id) {
		return turn.game().planets().findById(id);
	}
}
