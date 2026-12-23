package galaxy.battle.fleet;

import java.util.List;
import java.util.Optional;

/**
 * The fleet kinds the battle simulator can choose from, by name.
 */
public final class FleetKinds {
	private final List<FleetKind> kinds;

	/**
	 * Every kind the game comes with.
	 */
	public FleetKinds() {
		this(List.of(
				new SystemFleet(),
				new DronesFleet(),
				new ArmedDronesFleet()
		));
	}

	public FleetKinds(List<FleetKind> kinds) {
		this.kinds = List.copyOf(kinds);
	}

	public Optional<FleetKind> named(String name) {
		return kinds.stream().filter(kind -> kind.name().equals(name)).findFirst();
	}

	public List<String> names() {
		return kinds.stream().map(FleetKind::name).toList();
	}
}
