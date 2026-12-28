package galaxy.plus.snapshot;

import galaxy.race.RaceId;

import java.util.Locale;
import java.util.stream.Collectors;

/**
 * What the player is told when the game is over for them. It says the same as long as nothing new has happened.
 *
 * @param stay what they can do instead of leaving the game
 */
public record Ending(String title, String text, String stay) {

	/**
	 * The game is over for everybody.
	 */
	Ending(GalaxySnapshot galaxy) {
		this(
				galaxy.winners().contains(galaxy.player()) ? "You have won" : "You have lost",
				galaxy.winners().isEmpty()
						? "No race is left in turn %d, so nobody has won.".formatted(galaxy.turn())
						: String.format(Locale.ROOT, "%s won in turn %d, with %.1f%% of all votes. A race has one vote for every 1000 people on its planets.",
						galaxy.winners().stream().map(RaceId::value).collect(Collectors.joining(" and ")), galaxy.turn(), 100.0 * galaxy.shareOfWinners()),
				"Look at the map"
		);
	}

	/**
	 * The player's race has left the game, but others play on.
	 */
	Ending(RaceId player) {
		this("You are out of the game", "%s has no planets and no ships left. The other races play on, and you can watch them.".formatted(player.value()),
				"Keep watching");
	}
}
