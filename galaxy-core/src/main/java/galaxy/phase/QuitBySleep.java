package galaxy.phase;

import galaxy.Phase;
import galaxy.Race;
import galaxy.context.GameContext;

import java.util.random.RandomGenerator;

/**
 * Races whose players asked to quit, or gave no orders for too long, leave the game. Port of OpenGS's
 * {@code QuitBySleepPhase}.
 */
public final class QuitBySleep implements Phase {
	private final RandomGenerator random;

	/**
	 * @param random decides how much is left of planets that explode
	 */
	public QuitBySleep(RandomGenerator random) {
		this.random = random;
	}

	@Override
	public void execute(GameContext context) {
		for (Race race : context.races().playing()) {
			race.countDownToQuit();
			if (!race.quitCountdown().isOver()) {
				continue;
			}
			Departure departure = new Departure(race, context);
			if (race.quitCountdown().quitting()) {
				departure.leave();
			} else {
				departure.explode(random);
			}
		}
	}
}
