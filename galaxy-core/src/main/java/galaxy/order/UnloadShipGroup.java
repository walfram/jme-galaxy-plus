package galaxy.order;

import galaxy.GalaxyConstants;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.context.GameContext;
import galaxy.production.CapitalProduction;
import galaxy.ship.ShipGroup;

import java.util.OptionalDouble;

/**
 * Unloads a ship group at the planet it is at, by the rules of OpenGS's {@code UnloadShips}. Capital and
 * materials can be left at any planet. Colonists need one of their own race or a free one, which they
 * settle.
 */
public final class UnloadShipGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final OptionalDouble quantity;

	private UnloadShipGroup(Race race, ShipGroup shipGroup, OptionalDouble quantity) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.quantity = quantity;
	}

	/**
	 * Unloads everything.
	 */
	public UnloadShipGroup(Race race, ShipGroup shipGroup) {
		this(race, shipGroup, OptionalDouble.empty());
	}

	/**
	 * Unloads part of the cargo.
	 */
	public UnloadShipGroup(Race race, ShipGroup shipGroup, double quantity) {
		this(race, shipGroup, OptionalDouble.of(quantity));
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (!shipGroup.owner().equals(race)) {
			throw new IllegalArgumentException("Ship group %s does not belong to race %s".formatted(shipGroup.shipGroupId(), race.raceId()));
		}

		Planet planet = context.shipGroups().planetInReach(shipGroup)
				.orElseThrow(() -> new IllegalStateException("Ship group %s is not at a planet".formatted(shipGroup.shipGroupId())));

		if (shipGroup.cargo().quantity() <= 0.0) {
			throw new IllegalStateException("Ship group %s has no cargo on board".formatted(shipGroup.shipGroupId()));
		}

		boolean colonists = shipGroup.cargo() instanceof Colonists;
		if (colonists && planet.owner().filter(owner -> !owner.equals(race)).isPresent()) {
			throw new IllegalStateException("Planet %s belongs to another race, cannot unload colonists".formatted(planet.planetId()));
		}

		quantity.ifPresent(this::requirePossible);

		if (colonists && planet.owner().isEmpty()) {
			settle(planet, context);
		}
		planet.unload(shipGroup.unload(quantity.orElse(shipGroup.cargo().quantity())));
	}

	private void requirePossible(double requested) {
		int ships = shipGroup.groupSize();
		double onBoard = shipGroup.cargo().quantity();

		if (requested < GalaxyConstants.SMALLEST_CARGO * ships) {
			throw new IllegalArgumentException("Unload at least 0.01 per ship, requested %s for %d ships".formatted(requested, ships));
		}
		if (requested > onBoard + GalaxyConstants.CARGO_ALLOWANCE * ships) {
			throw new IllegalArgumentException("Ship group %s carries only %s, requested %s".formatted(shipGroup.shipGroupId(), onBoard, requested));
		}
	}

	/**
	 * A new colony makes capital until its owner orders something else.
	 */
	private void settle(Planet planet, GameContext context) {
		planet.changeOwner(race);
		context.productions().start(planet, race, new CapitalProduction(planet));
	}
}
