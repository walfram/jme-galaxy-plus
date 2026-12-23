package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import galaxy.Race;
import galaxy.race.RaceId;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class Races {

	private final Map<RaceId, Race> races;

	public Races(Map<RaceId, Race> races) {
		this.races = races;
	}

	public Races(List<Race> races) {
		this(
				races.stream()
						.collect(
								Collectors.toUnmodifiableMap(
										Race::raceId,
										Function.identity()
								)
						)
		);
	}

	public Races(final JsonNode src) {
		this(
				src.propertyStream().map(field -> new Race(field.getKey(), field.getValue())).toList()
		);
	}

	public int size() {
		return races.size();
	}

	public Race raceById(RaceId raceId) {
		return Optional.ofNullable(races.get(raceId))
				.orElseThrow(() -> new IllegalArgumentException("Unknown race %s".formatted(raceId.value())));
	}

	public Race raceById(String raceId) {
		return raceById(new RaceId(raceId));
	}
}
