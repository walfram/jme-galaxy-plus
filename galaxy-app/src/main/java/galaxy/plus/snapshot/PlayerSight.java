package galaxy.plus.snapshot;

import galaxy.Race;
import galaxy.context.FullVisibility;
import galaxy.context.GameContext;
import galaxy.context.RaceVisibility;
import galaxy.context.Visibility;
import galaxy.race.RaceId;

import java.util.Optional;

/**
 * What the person at the screen may see. Somebody who still plays sees what their race sees. When the game is over, or
 * their race has left it, nothing is hidden any more.
 */
public record PlayerSight(GameContext game, RaceId player) {

	/**
	 * As it is now. It doesn't follow later changes of the game.
	 */
	public Visibility visibility() {
		return race().filter(race -> !game.victory().isOver()).map(race -> new RaceVisibility(race, game).now())
				.orElseGet(() -> new FullVisibility(game));
	}

	/**
	 * Empty if it has left the game.
	 */
	Optional<Race> race() {
		return game.races().playing().stream().filter(race -> race.raceId().equals(player)).findFirst();
	}
}
