package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;

import java.util.List;

/**
 * Gives a whole fleet to another race, by the rules of {@link GiftShipGroup}. It stays together, and is named
 * after the giver, such as {@code Red_Strike}.
 */
public final class GiftFleet implements Order {
	private final Race race;
	private final String name;
	private final Race recipient;

	public GiftFleet(Race race, String name, Race recipient) {
		this.race = race;
		this.name = name;
		this.recipient = recipient;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		Gift gift = new Gift(race, recipient);
		gift.requirePossible(context);

		List<ShipGroup> groups = context.shipGroups().fleet(race, name);
		String newName = freeName(context.shipGroups());
		groups.forEach(group -> context.shipGroups().joinFleet(gift.handOver(group, context), newName));
	}

	private String freeName(ShipGroups shipGroups) {
		String wanted = race.raceId().value() + "_" + name;
		String free = wanted;
		for (int number = 2; shipGroups.hasFleet(recipient, free); number++) {
			free = wanted + "_" + number;
		}
		return free;
	}
}
