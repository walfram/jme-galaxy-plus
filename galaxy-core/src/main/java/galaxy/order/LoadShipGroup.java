package galaxy.order;

import galaxy.cargo.Cargo;
import galaxy.cargo.EmptyCargo;
import galaxy.GalaxyConstants;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

import java.util.Objects;

public final class LoadShipGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final Cargo cargo;

	public LoadShipGroup(Race race, ShipGroup shipGroup, Cargo cargo) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.cargo = cargo;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (!Objects.equals(shipGroup.owner(), race)) {
			throw new IllegalStateException("Ship group %s does not belong to race %s".formatted(shipGroup.shipGroupId(), race.raceId()));
		}

		Planet planet = context.shipGroups().planetInReach(shipGroup)
				.orElseThrow(() -> new IllegalStateException("Ship group %s is not at a planet".formatted(shipGroup.shipGroupId())));

		if (planet.owner().isEmpty()) {
			throw new IllegalStateException("Planet %s is uninhabited, cannot load ship group".formatted(planet.planetId()));
		}

		if (!Objects.equals(planet.owner().get(), race)) {
			throw new IllegalStateException("Planet %s is not owned by %s, cannot load ship group".formatted(planet.planetId(), race.raceId()));
		}

		if (cargo instanceof EmptyCargo) {
			throw new IllegalStateException("No cargo to load was given for ship group %s".formatted(shipGroup.shipGroupId()));
		}

		double quantity = quantityToLoad(planet.stockOf(cargo));
		// refuses another kind of cargo before anything is taken from the planet
		shipGroup.cargoAfterLoading(cargo.share(0.0));
		shipGroup.load(planet.withdraw(cargo, quantity));
	}

	/**
	 * The requested quantity, or all of the stock if there is less. As in OpenGS, asking for more
	 * than fits is refused, even if the stock itself would fit.
	 */
	private double quantityToLoad(Cargo stock) {
		double available = shipGroup.availableCapacity();

		if (available <= 0.0) {
			throw new IllegalArgumentException("Ship group %s has no free cargo space".formatted(shipGroup.shipGroupId()));
		}

		if (cargo.quantity() < GalaxyConstants.SMALLEST_CARGO * shipGroup.groupSize()) {
			throw new IllegalArgumentException("Load at least 0.01 per ship, requested %s for %d ships".formatted(cargo.quantity(), shipGroup.groupSize()));
		}

		if (cargo.quantity() > available + GalaxyConstants.CARGO_ALLOWANCE * shipGroup.groupSize()) {
			throw new IllegalArgumentException("Cargo capacity exceeded, available %s, requested %s".formatted(available, cargo.quantity()));
		}

		double quantity = Math.min(stock.quantity(), Math.min(cargo.quantity(), available));

		if (quantity <= 0.0) {
			throw new IllegalStateException("Nothing to load to ship group %s, requested %s, in stock %s".formatted(shipGroup.shipGroupId(), cargo, stock));
		}

		return quantity;
	}
}
