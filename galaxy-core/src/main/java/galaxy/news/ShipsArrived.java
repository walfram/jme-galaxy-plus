package galaxy.news;

import galaxy.Planet;
import galaxy.Race;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;

/**
 * Ships reached their destination. Some of them may have been destroyed there in the same turn.
 *
 * @param ships how many arrived
 */
public record ShipsArrived(Race owner, ShipType design, int ships, Planet planet) implements TurnEvent {

	public ShipsArrived(ShipGroup group, Planet planet) {
		this(group.owner(), group.type(), group.groupSize(), planet);
	}
}
