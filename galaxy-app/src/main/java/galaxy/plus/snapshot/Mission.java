package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.Travel;
import galaxy.context.GameContext;
import galaxy.context.RaceVisibility;
import galaxy.context.SendingRange;
import galaxy.context.Visibility;
import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroup;

import java.util.List;

/**
 * Something the player looks for a planet for, and what each planet would be as the destination.
 *
 * @param question what the player reads as long as no planet is under the mouse
 * @param origin   where it starts
 */
public record Mission(String title, String question, PlanetId origin, List<Target> targets) {

	public Mission {
		targets = List.copyOf(targets);
	}

	/**
	 * Sends ships.
	 *
	 * @param ships how many of the group go
	 */
	public Mission(GameContext game, ShipGroup group, int ships, Planet origin) {
		this("Send %d x %s".formatted(ships, group.type().name()), group.owner(), group.speed(), origin, game);
	}

	/**
	 * Sends a whole fleet.
	 *
	 * @param member any group of the fleet
	 */
	public Mission(GameContext game, String fleet, ShipGroup member, Planet origin) {
		this("Send " + fleet, member.owner(), game.shipGroups().travelSpeed(member), origin, game);
	}

	private Mission(String title, Race race, double speed, Planet origin, GameContext game) {
		this(title, origin, game, new SendingRange(race, game.planets(), game.map()), new Travel(game.map(), speed), new RaceVisibility(race, game).now());
	}

	private Mission(String title, Planet origin, GameContext game, SendingRange range, Travel travel, Visibility sight) {
		this(
				title,
				"Click on the planet to send them to. Those with a green ring are within reach.",
				origin.planetId(),
				game.planets().all().stream()
						.map(planet -> range.covers(planet)
								? new Target(planet.planetId(), true, planet.equals(origin)
										? "They stay at planet %s".formatted(sight.nameOf(planet))
										: "Planet %s: %s".formatted(sight.nameOf(planet), new Turns(travel.turns(origin.coordinates(), planet.coordinates())).text()))
								: new Target(planet.planetId(), false, range.explain(planet, sight.nameOf(planet))))
						.toList()
		);
	}

	/**
	 * @throws IllegalArgumentException if there is no such planet
	 */
	public Target target(PlanetId id) {
		return targets.stream().filter(target -> target.planet().equals(id)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("There is no planet %s".formatted(id.value())));
	}

	/**
	 * Where it can go, without the planet it starts at.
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
