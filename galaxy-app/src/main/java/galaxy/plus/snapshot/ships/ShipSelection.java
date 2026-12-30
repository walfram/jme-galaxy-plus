package galaxy.plus.snapshot.ships;

import galaxy.cargo.Cargo;
import galaxy.plus.snapshot.ShipGroupSnapshot;

import java.util.List;
import java.util.Optional;

/**
 * The ships at a planet that the player wants to do something with: some or all of a group, or a whole fleet.
 *
 * @param fleet its name if it is a whole fleet
 */
public record ShipSelection(List<Part> parts, Optional<String> fleet) {

	/**
	 * Some ships of a group.
	 */
	record Part(ShipGroupSnapshot group, int ships) {

		/**
		 * Their share of what the group has on board.
		 */
		Cargo cargo() {
			return group.hold().cargo().share((double) ships / group.ships());
		}
	}

	public ShipSelection {
		parts = List.copyOf(parts);
	}

	public ShipSelection(ShipGroupSnapshot group, int ships) {
		this(List.of(new Part(group, ships)), Optional.empty());
	}

	/**
	 * @param members all groups of the fleet
	 */
	ShipSelection(String fleet, List<ShipGroupSnapshot> members) {
		this(members.stream().map(group -> new Part(group, group.ships())).toList(), Optional.of(fleet));
	}

	/**
	 * Such as "3 x Drone" or "Strike (13 ships)".
	 */
	public String text() {
		return fleet.map(name -> "%s (%s)".formatted(name, ships() == 1 ? "1 ship" : ships() + " ships"))
				.orElseGet(() -> "%d x %s".formatted(ships(), parts.getFirst().group().design().name()));
	}

	public int ships() {
		return parts.stream().mapToInt(Part::ships).sum();
	}

	List<ShipGroupSnapshot> groups() {
		return parts.stream().map(Part::group).toList();
	}
}
