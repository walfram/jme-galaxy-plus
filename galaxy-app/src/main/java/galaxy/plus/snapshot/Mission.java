package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Travel;
import galaxy.context.GameContext;
import galaxy.context.SendingRange;
import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

import java.util.List;

/**
 * Ships the player wants to send, and what each planet would be as their destination.
 *
 * @param ships  how many of the group go
 * @param origin where they start
 */
public record Mission(ShipGroupId group, int ships, String design, PlanetId origin, List<Target> targets) {

	public Mission {
		targets = List.copyOf(targets);
	}

	public Mission(GameContext game, ShipGroup group, int ships, Planet origin) {
		this(group, ships, origin, game, new SendingRange(group.owner(), game.planets(), game.map()), new Travel(game.map(), group.speed()));
	}

	private Mission(ShipGroup group, int ships, Planet origin, GameContext game, SendingRange range, Travel travel) {
		this(group.shipGroupId(), ships, group.type().name(), origin.planetId(), game.planets().all().stream()
				.map(planet -> range.covers(planet)
						? new Target(planet.planetId(), true, planet.equals(origin)
								? "They stay at planet %s".formatted(planet.name())
								: "Planet %s: %s".formatted(planet.name(), new Turns(travel.turns(origin.coordinates(), planet.coordinates())).text()))
						: new Target(planet.planetId(), false, range.explain(planet)))
				.toList());
	}

	public String title() {
		return "Send %d x %s".formatted(ships, design);
	}

	/**
	 * @throws IllegalArgumentException if there is no such planet
	 */
	public Target target(PlanetId id) {
		return targets.stream().filter(target -> target.planet().equals(id)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("There is no planet %s".formatted(id.value())));
	}

	/**
	 * Where the ships can go, without the planet they are at.
	 */
	public List<PlanetId> reachable() {
		return targets.stream().filter(Target::isReachable).map(Target::planet).filter(id -> !id.equals(origin)).toList();
	}

	/**
	 * @param text what the player reads about it: how long the way is, or why ships can't go there
	 */
	public record Target(PlanetId planet, boolean isReachable, String text) {
	}
}
