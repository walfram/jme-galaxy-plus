package galaxy.order;

import galaxy.cargo.Cargo;
import galaxy.GalaxyConstants;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Capital;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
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

		switch (cargo) {
			case Colonists col -> loadColonists(planet);
			case Capital cap -> loadCapital(planet);
			case Materials mat -> loadMaterials(planet);
			case EmptyCargo empty -> throw new IllegalStateException("No cargo to load was given for ship group %s".formatted(shipGroup.shipGroupId()));
		}
	}

	private void loadMaterials(Planet planet) {
		double quantity = quantityToLoad(planet.materials());

		shipGroup.cargoAfterLoading(new Materials(quantity));
		shipGroup.load(planet.withdrawMaterials(quantity));
	}

	private void loadCapital(Planet planet) {
		double quantity = quantityToLoad(planet.capital());

		shipGroup.cargoAfterLoading(new Capital(quantity));
		shipGroup.load(planet.withdrawCapital(quantity));
	}

	private void loadColonists(Planet planet) {
		double quantity = quantityToLoad(planet.colonists());

		shipGroup.cargoAfterLoading(new Colonists(quantity));
		shipGroup.load(planet.withdrawColonists(quantity));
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
