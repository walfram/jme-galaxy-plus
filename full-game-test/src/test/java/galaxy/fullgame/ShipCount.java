package galaxy.fullgame;

import galaxy.Race;
import galaxy.battle.report.GroupState;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.state.ShipGroupState;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * How many ships of each type every race had before a turn. During the turn ships may only be lost in battles and
 * only be gained where a planet builds them.
 */
final class ShipCount {
	private final Map<Kind, Integer> ships = new HashMap<>();
	private final GameContext game;

	/**
	 * Counts the ships as they are now.
	 */
	ShipCount(GameContext game) {
		this.game = game;
		new WholeMap(game).ships().stream()
				.map(ShipGroupState::group)
				.forEach(group -> ships.merge(new Kind(group), group.groupSize(), Integer::sum));
	}

	/**
	 * Compares the ships after the turn with these. Races that have left the game are not compared.
	 */
	void requireExplained() {
		ShipCount after = new ShipCount(game);
		Map<Kind, Integer> lost = lostInBattles();

		for (Race race : game.races().playing()) {
			Stream.concat(ships.keySet().stream(), after.ships.keySet().stream())
					.distinct()
					.filter(kind -> kind.race().equals(race.raceId().value()))
					.forEach(kind -> {
						int expected = ships.getOrDefault(kind, 0) - lost.getOrDefault(kind, 0);
						int found = after.ships.getOrDefault(kind, 0);
						ShipType type = race.shipType(kind.type());
						assertTrue(found == expected || found > expected && game.productions().isBuilding(race, type),
								() -> "Expected %d ships of %s, but found %d".formatted(expected, kind, found));
					});
		}
	}

	private Map<Kind, Integer> lostInBattles() {
		Map<Kind, Integer> lost = new HashMap<>();
		game.battles().all().stream()
				.flatMap(battle -> battle.report().groups().stream())
				.forEach(group -> lost.merge(new Kind(group), group.lost(), Integer::sum));
		return lost;
	}

	private record Kind(String race, String type) {
		Kind(ShipGroup group) {
			this(group.owner().raceId().value(), group.type().name());
		}

		Kind(GroupState group) {
			this(group.race(), group.design().name());
		}
	}
}
