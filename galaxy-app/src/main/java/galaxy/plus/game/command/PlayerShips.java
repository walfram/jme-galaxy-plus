package galaxy.plus.game.command;

import galaxy.Order;
import galaxy.Planet;
import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Finds the ships that the player gives orders to, and says what has become of them.
 */
final class PlayerShips {
	private final PlayerTurn turn;

	PlayerShips(PlayerTurn turn) {
		this.turn = turn;
	}

	/**
	 * @throws IllegalStateException if there is no such group any more
	 */
	ShipGroup group(ShipGroupId id) {
		return turn.game().shipGroups().findById(id).orElseThrow(() -> new IllegalStateException("These ships are no longer in the game"));
	}

	/**
	 * The planet that ships can be sent from.
	 *
	 * @throws IllegalStateException if they can't be sent
	 */
	Planet origin(ShipGroup group) {
		return turn.game().shipGroups().departurePlanet(group)
				.orElseThrow(() -> new IllegalStateException("%s can't be sent now".formatted(group.label())));
	}

	/**
	 * Some ships of a group in words, such as "3 x Drone".
	 */
	String label(ShipGroupId id, int ships) {
		return turn.game().shipGroups().findById(id).map(group -> "%d x %s".formatted(ships, group.type().name())).orElse("ships");
	}

	/**
	 * Does something with ships that stay at their planet.
	 *
	 * @param what it does, as it follows the word "Undo"
	 * @param part the ID the ships get if others of their group stay behind
	 */
	ShipOutcome handle(String what, ShipGroupId id, ShipGroupId part, Supplier<Order> order) {
		return turn.give(what, order).<ShipOutcome>map(ShipOutcome.Refused::new).orElseGet(() -> {
			ShipGroup handled = turn.game().shipGroups().findById(part).orElseGet(() -> group(id));
			return new ShipOutcome.Stayed(planetOf(handled).orElseThrow(), handled.shipGroupId());
		});
	}

	/**
	 * Does something after which the player no longer has the ships.
	 *
	 * @param what it does, as it follows the word "Undo"
	 */
	ShipOutcome partWith(String what, ShipGroupId id, Supplier<Order> order) {
		// afterwards there may be no group to ask
		Optional<PlanetId> planet = planetOf(group(id));
		if (planet.isEmpty()) {
			return new ShipOutcome.Refused("These ships are not at a planet");
		}
		return turn.give(what, order).<ShipOutcome>map(ShipOutcome.Refused::new).orElseGet(() -> new ShipOutcome.Gone(planet.orElseThrow()));
	}

	private Optional<PlanetId> planetOf(ShipGroup group) {
		return turn.game().shipGroups().planetInReach(group).map(Planet::planetId);
	}
}
