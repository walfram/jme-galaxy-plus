package galaxy.context;

import galaxy.Race;
import galaxy.ship.ShipGroup;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Which ship group is in which fleet. A fleet is nothing but its groups, so there are no empty ones.
 * {@link ShipGroups} keeps this in step with the groups there are.
 */
final class Fleets {
	private final Map<ShipGroup, String> names = new IdentityHashMap<>();

	/**
	 * The group leaves the fleet it was in, if any. Names only have to differ within a race.
	 */
	void join(ShipGroup group, String name) {
		if (name.isBlank()) {
			throw new IllegalArgumentException("A fleet needs a name");
		}
		names.put(group, name);
	}

	/**
	 * Changes nothing if the group is in no fleet.
	 */
	void leave(ShipGroup group) {
		names.remove(group);
	}

	void removeAllOf(Race owner) {
		names.keySet().removeIf(group -> group.owner().equals(owner));
	}

	Optional<String> nameFor(ShipGroup group) {
		return Optional.ofNullable(names.get(group));
	}

	boolean contains(Race owner, String name, ShipGroup group) {
		return group.owner().equals(owner) && name.equals(names.get(group));
	}
}
