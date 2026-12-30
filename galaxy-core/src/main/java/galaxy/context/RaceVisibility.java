package galaxy.context;

import galaxy.GalaxyConstants;
import galaxy.Planet;
import galaxy.Race;
import galaxy.planet.Coordinates;
import galaxy.state.InHyperspace;
import galaxy.state.InOrbit;
import galaxy.state.InTransfer;
import galaxy.state.InUpgrade;
import galaxy.state.Launched;
import galaxy.state.ShipGroupState;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What a race can see. It knows its own planets, those where it has ships, and all ships there. Of foreign ships between
 * planets it only knows those that come to its planets, and that something is there if it is close to one of them. Port
 * of OpenGS's {@code Race.isVisible} and of its reports on groups in space.
 * <p>
 * It follows every change of the game, and so goes through all ship groups for each answer. Ask {@link #now()} where many
 * questions follow each other.
 */
public final class RaceVisibility implements Visibility {
	private final Race race;
	private final GameContext game;

	public RaceVisibility(Race race, GameContext game) {
		this.race = race;
		this.game = game;
	}

	@Override
	public boolean identifies(Planet planet) {
		return isOwn(planet) || game.shipGroups().all().stream().filter(this::isOwn).anyMatch(state -> looksAt(state).filter(planet::equals).isPresent());
	}

	/**
	 * All planets that it {@link #identifies}.
	 */
	public Set<Planet> identified() {
		return Stream.concat(
				game.planets().ownedBy(race).stream(),
				game.shipGroups().all().stream().filter(this::isOwn).flatMap(state -> looksAt(state).stream())
		).collect(Collectors.toUnmodifiableSet());
	}

	/**
	 * What the race sees at this moment. It stays the same when the game changes.
	 */
	public Visibility now() {
		return new MomentaryVisibility(identified(), ships(), approaches(), unidentified());
	}

	/**
	 * Foreign ships look as if they stayed at their planet, whatever they were ordered to do.
	 */
	@Override
	public List<ShipGroupState> ships() {
		Set<Planet> known = identified();
		return game.shipGroups().all().stream()
				.flatMap(state -> isOwn(state)
						? Stream.of(state)
						: place(state).filter(known::contains).map(planet -> new InOrbit(state.group(), planet)).stream())
				.toList();
	}

	@Override
	public List<Approach> approaches() {
		return foreignInHyperspace().filter(state -> isOwn(state.destination())).map(state -> new Approach(state, game.shipGroups())).toList();
	}

	@Override
	public List<Coordinates> unidentified() {
		return foreignInHyperspace().filter(state -> !isOwn(state.destination())).map(InHyperspace::coordinates).filter(this::isClose).distinct().toList();
	}

	private Stream<InHyperspace> foreignInHyperspace() {
		return game.shipGroups().inHyperspace().stream().filter(state -> !isOwn(state));
	}

	private boolean isClose(Coordinates place) {
		double range = GalaxyConstants.VIEWING_RANGE * race.techLevels().engines().rounded().value();
		return game.planets().ownedBy(race).stream().anyMatch(planet -> game.map().distance(planet.coordinates(), place) <= range);
	}

	private boolean isOwn(Planet planet) {
		return planet.owner().filter(race::equals).isPresent();
	}

	private boolean isOwn(ShipGroupState state) {
		return state.group().owner().equals(race);
	}

	/**
	 * The planet a group is at, if any.
	 */
	private Optional<Planet> place(ShipGroupState state) {
		return switch (state) {
			case InOrbit orbit -> Optional.of(orbit.planet());
			case InUpgrade upgrade -> Optional.of(upgrade.planet());
			case Launched launched -> Optional.of(launched.origin());
			case InTransfer transfer -> Optional.of(transfer.origin());
			case InHyperspace travelling -> Optional.empty();
		};
	}

	/**
	 * The planet a group sees for its owner. Ships that were given away this turn don't see any for their new owner yet.
	 */
	private Optional<Planet> looksAt(ShipGroupState state) {
		return state instanceof InTransfer ? Optional.empty() : place(state);
	}
}
