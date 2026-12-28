package galaxy.plus.game;

import galaxy.players.Player;
import galaxy.players.SimplePlayer;
import galaxy.race.RaceId;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The races that nobody at the screen controls. Some attack early with few ships, others wait until they have more.
 */
record Opponents(List<RaceId> races) {
	private static final List<Integer> WAVE_SIZES = List.of(10, 15, 20);

	Opponents {
		races = List.copyOf(races);
	}

	/**
	 * All races but that of the person.
	 */
	Opponents(List<RaceId> all, RaceId person) {
		this(all.stream().filter(race -> !race.equals(person)).toList());
	}

	/**
	 * An automatic player for each of them.
	 */
	List<Player> players() {
		return IntStream.range(0, races.size())
				.<Player>mapToObj(i -> new SimplePlayer(races.get(i).value(), WAVE_SIZES.get(i % WAVE_SIZES.size())))
				.toList();
	}
}
