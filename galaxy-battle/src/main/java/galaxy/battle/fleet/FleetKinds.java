package galaxy.battle.fleet;

import java.util.List;
import java.util.Optional;

/**
 * Every fleet kind the battle simulator knows, by name.
 */
public final class FleetKinds {
	private static final List<FleetKind> ALL = List.of(
			new SystemFleet(),
			new DronesFleet(),
			new ArmedDronesFleet()
	);

	private FleetKinds() {
	}

	public static List<FleetKind> all() {
		return ALL;
	}

	public static Optional<FleetKind> named(String name) {
		return ALL.stream().filter(kind -> kind.name().equals(name)).findFirst();
	}

	public static List<String> names() {
		return ALL.stream().map(FleetKind::name).toList();
	}
}
