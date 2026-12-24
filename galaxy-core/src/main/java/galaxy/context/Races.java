package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Race;
import galaxy.race.RaceId;

import java.util.LinkedHashMap;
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
				(Map<RaceId, Race>) races.stream()
						.collect(
								Collectors.toMap(
										Race::raceId,
										Function.identity(),
										(race, other) -> {
											throw new IllegalArgumentException("Duplicate race %s".formatted(race.raceId().value()));
										},
										LinkedHashMap::new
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

	public List<Race> withoutOrders() {
		return races.values().stream()
				.filter(race -> !race.hasGivenOrders())
				.toList();
	}

	public void forgetOrders() {
		races.values().forEach(Race::forgetOrders);
	}

	public Race raceById(RaceId raceId) {
		return Optional.ofNullable(races.get(raceId))
				.orElseThrow(() -> new IllegalArgumentException("Unknown race %s".formatted(raceId.value())));
	}

	public Race raceById(String raceId) {
		return raceById(new RaceId(raceId));
	}

	public void serializeTo(ObjectNode target) {
		races.values().forEach(race -> race.serializeTo(target.putObject(race.raceId().value())));
	}
}
