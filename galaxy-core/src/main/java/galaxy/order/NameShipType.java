package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipType;

/**
 * Gives a ship type of the race a new name, and with it all ships of this type. If the race already has the same
 * design under that name, the two types become one. Port of OpenGS's {@code RenameShipType}.
 */
public final class NameShipType implements Order {
	private final Race race;
	private final ShipType shipType;
	private final String name;

	public NameShipType(Race race, ShipType shipType, String name) {
		this.race = race;
		this.shipType = shipType;
		this.name = name;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (context.productions().isBuilding(race, shipType)) {
			throw new IllegalStateException("Cannot rename ship type %s, race %s is still building it".formatted(shipType.name(), race.raceId().value()));
		}

		ShipType renamed = race.shipTypes().rename(shipType, name);
		context.shipGroups().renameType(race, shipType, renamed.name());
	}
}
