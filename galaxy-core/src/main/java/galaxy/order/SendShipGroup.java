package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.RaceVisibility;
import galaxy.context.SendingRange;
import galaxy.ship.ShipGroup;

import java.util.Objects;
import java.util.Optional;

/**
 * Sends a ship group to another planet. Until the turn runs, it can be sent somewhere else instead, or
 * back to the planet it starts from, which cancels the launch. The group leaves its fleet; to send that as a
 * whole, use {@link SendFleet}.
 */
public final class SendShipGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final Planet origin;
	private final Planet destination;

	public SendShipGroup(Race race, ShipGroup shipGroup, Planet origin, Planet destination) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.origin = origin;
		this.destination = destination;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		check(context);
		context.shipGroups().leaveFleet(shipGroup);
		if (destination.equals(origin)) {
			context.shipGroups().cancelLaunch(shipGroup);
		} else {
			context.shipGroups().launch(shipGroup, destination);
		}
	}

	/**
	 * Refuses the order if it can't be carried out. Changes nothing.
	 */
	void check(GameContext context) {
		if (!Objects.equals(shipGroup.owner(), race)) {
			throw new IllegalArgumentException("Ship group %s does not belong to race %s".formatted(shipGroup.label(), race.raceId().value()));
		}

		Optional<Planet> departure = context.shipGroups().departurePlanet(shipGroup);

		if (departure.filter(origin::equals).isEmpty()) {
			throw new IllegalStateException("Ship group %s can't start from %s".formatted(shipGroup.label(), origin.name()));
		}

		if (shipGroup.speed() <= 0.0) {
			throw new IllegalStateException("Ship group %s cannot move, its speed is zero".formatted(shipGroup.label()));
		}

		SendingRange range = new SendingRange(race, context.planets(), context.map());
		if (!range.covers(destination)) {
			throw new IllegalStateException(range.explain(destination, new RaceVisibility(race, context).nameOf(destination)));
		}
	}

}
