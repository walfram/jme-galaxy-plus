package galaxy.plus.snapshot;

import java.util.List;
import java.util.Optional;

/**
 * The fleet a ship group of the player is in, and those it could join.
 *
 * @param name     of its fleet, or empty if it is in none
 * @param ships    in this fleet
 * @param canSend  whether the whole fleet can leave now
 * @param others   names of the other fleets that are at the same place and go the same way
 * @param freeName for a new fleet
 */
public record FleetFacts(Optional<String> name, int ships, boolean canSend, List<String> others, String freeName) {

	public FleetFacts {
		others = List.copyOf(others);
	}

	/**
	 * Nothing is known.
	 */
	public FleetFacts() {
		this(Optional.empty(), 0, false, List.of(), "");
	}

	/**
	 * @param own    all groups of the player at the same planet
	 * @param fleets names of all fleets of the player, wherever they are
	 */
	FleetFacts(ShipGroupSnapshot group, List<ShipGroupSnapshot> own, List<String> fleets) {
		this(
				group,
				own.stream().filter(other -> group.fleet().isPresent() && other.fleet().equals(group.fleet())).toList(),
				own.stream().filter(group::isSameWayAs).flatMap(other -> other.fleet().stream()).distinct()
						.filter(name -> group.fleet().filter(name::equals).isEmpty()).toList(),
				new FreeName("Fleet", fleets).value()
		);
	}

	private FleetFacts(ShipGroupSnapshot group, List<ShipGroupSnapshot> members, List<String> others, String freeName) {
		this(group.fleet(), members.stream().mapToInt(ShipGroupSnapshot::ships).sum(), !members.isEmpty() && members.stream().allMatch(ShipGroupSnapshot::canStart), others, freeName);
	}

	public String text() {
		return name.map(fleet -> "%s: %s".formatted(fleet, ships == 1 ? "1 ship" : ships + " ships")).orElse("In no fleet");
	}
}
