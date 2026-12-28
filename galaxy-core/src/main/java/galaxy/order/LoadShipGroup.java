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
		double quantity = check(context, shipGroup);
		shipGroup.load(requirePlanet(context).withdraw(cargo, quantity));
	}

	/**
	 * Refuses the order if it can't be carried out. Changes nothing.
	 *
	 * @param loading the ships to load: the group, or the same ships as some of it
	 * @return how much they would take
	 */
	double check(GameContext context, ShipGroup loading) {
		if (!Objects.equals(shipGroup.owner(), race)) {
			throw new IllegalStateException("Ship group %s does not belong to race %s".formatted(shipGroup.label(), race.raceId().value()));
		}

		Planet planet = requirePlanet(context);

		if (planet.owner().isEmpty()) {
			throw new IllegalStateException("Planet %s is uninhabited, cannot load ship group".formatted(planet.name()));
		}

		if (!Objects.equals(planet.owner().get(), race)) {
			throw new IllegalStateException("Planet %s is not owned by %s, cannot load ship group".formatted(planet.name(), race.raceId().value()));
		}

		if (cargo instanceof EmptyCargo) {
			throw new IllegalStateException("No cargo to load was given for ship group %s".formatted(shipGroup.label()));
		}

		double quantity = quantityToLoad(planet.stockOf(cargo), loading);
		// refuses another kind of cargo before anything is taken from the planet
		loading.cargoAfterLoading(cargo.share(0.0));
		return quantity;
	}

	private Planet requirePlanet(GameContext context) {
		return context.shipGroups().planetInReach(shipGroup)
				.orElseThrow(() -> new IllegalStateException("Ship group %s is not at a planet".formatted(shipGroup.label())));
	}

	/**
	 * The requested quantity, or all of the stock if there is less. As in OpenGS, asking for more
	 * than fits is refused, even if the stock itself would fit.
	 */
	private double quantityToLoad(Cargo stock, ShipGroup loading) {
		double available = loading.availableCapacity();

		if (available <= 0.0) {
			throw new IllegalArgumentException("Ship group %s has no free cargo space".formatted(loading.label()));
		}

		if (cargo.quantity() < GalaxyConstants.SMALLEST_CARGO * loading.groupSize()) {
			throw new IllegalArgumentException("Load at least 0.01 per ship, requested %s for %d ships".formatted(cargo.quantity(), loading.groupSize()));
		}

		if (cargo.quantity() > available + GalaxyConstants.CARGO_ALLOWANCE * loading.groupSize()) {
			throw new IllegalArgumentException("Cargo capacity exceeded, available %s, requested %s".formatted(available, cargo.quantity()));
		}

		double quantity = Math.min(stock.quantity(), Math.min(cargo.quantity(), available));

		if (quantity <= 0.0) {
			throw new IllegalStateException("Nothing to load to ship group %s, requested %s, in stock %s".formatted(loading.label(), cargo, stock));
		}

		return quantity;
	}
}
