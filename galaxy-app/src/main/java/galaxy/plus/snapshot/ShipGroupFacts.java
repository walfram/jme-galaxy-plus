package galaxy.plus.snapshot;

import galaxy.planet.PlanetId;

import java.util.List;

/**
 * The ship groups at a planet, and which of them the player can send away.
 *
 * @param sendable part of the groups
 */
public record ShipGroupFacts(List<ShipGroupSnapshot> groups, List<ShipGroupSnapshot> sendable) {

	public ShipGroupFacts {
		groups = List.copyOf(groups);
		sendable = List.copyOf(sendable);
	}

	public ShipGroupFacts(GalaxySnapshot galaxy, PlanetId planet) {
		this(galaxy.shipsAt(planet), galaxy.shipsAt(planet).stream()
				.filter(group -> galaxy.takesOrders() && group.owner().equals(galaxy.player()) && group.canStart())
				.toList());
	}

	public boolean canSend(ShipGroupSnapshot group) {
		return sendable.contains(group);
	}
}
