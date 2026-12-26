package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonChildren;
import galaxy.Race;
import galaxy.race.RaceId;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class Races {

	private final Map<RaceId, Race> races;
	private final Set<RaceId> quit;

	/**
	 * @param races races still in the game
	 * @param quit  races that have left it
	 * @throws IllegalArgumentException if a race votes for one that isn't in the game
	 */
	public Races(Map<RaceId, Race> races, Set<RaceId> quit) {
		this.races = new LinkedHashMap<>(new ValidVotes(races).races());
		this.quit = new LinkedHashSet<>(quit);
	}

	public Races(Map<RaceId, Race> races) {
		this(races, Set.of());
	}

	public Races(List<Race> races) {
		this(races, Set.of());
	}

	private Races(List<Race> races, Set<RaceId> quit) {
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
						),
				quit
		);
	}

	public Races(JsonNode src) {
		this(src, MissingNode.getInstance());
	}

	/**
	 * @param quit list of the IDs of races that have left the game; may be missing
	 */
	public Races(JsonNode src, JsonNode quit) {
		this(
				new JsonChildren(src, "factions").fields().map(field -> new Race(field.getKey(), field.getValue())).toList(),
				new JsonChildren(quit, "quitRaces").items().map(id -> new RaceId(id.asText())).collect(Collectors.toCollection(LinkedHashSet::new))
		);
	}

	public int size() {
		return races.size();
	}

	/**
	 * The races still in the game. The list doesn't change when one of them leaves.
	 */
	public List<Race> playing() {
		return List.copyOf(races.values());
	}

	/**
	 * The race leaves the game for good. Races that voted for it vote for themselves again.
	 */
	public void remove(Race race) {
		if (races.remove(race.raceId()) == null) {
			throw new IllegalArgumentException("Race %s isn't in the game".formatted(race.raceId().value()));
		}
		quit.add(race.raceId());
		races.values().stream()
				.filter(voter -> voter.votesFor().equals(race.raceId()))
				.forEach(voter -> voter.voteFor(voter));
	}

	public boolean hasQuit(Race race) {
		return quit.contains(race.raceId());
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

	public void serializeQuitTo(ArrayNode target) {
		quit.forEach(raceId -> target.add(raceId.value()));
	}

	public void serializeTo(ObjectNode target) {
		races.values().forEach(race -> race.serializeTo(target.putObject(race.raceId().value())));
	}
}
