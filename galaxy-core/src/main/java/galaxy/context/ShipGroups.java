package galaxy.context;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.state.*;

import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class ShipGroups {

	private final Map<ShipGroup, ShipGroupState> states = new LinkedHashMap<>();
	private final Fleets fleets = new Fleets();

	public ShipGroups() {
		this(Map.of());
	}

	public ShipGroups(Map<ShipGroup, ShipGroupState> states) {
		this.states.putAll(states);
	}

	// --- transitions -------------------------------------------------------

	public void orbit(ShipGroup group, Planet planet) {
		if (states.putIfAbsent(group, new InOrbit(group, planet)) != null) {
			throw new IllegalStateException("Ship group %s is already tracked".formatted(group));
		}
	}

	/**
	 * A group already launched gets the new destination instead.
	 */
	public void launch(ShipGroup group, Planet destination) {
		states.put(group, new Launched(group, requireDeparturePlanet(group), destination));
	}

	/**
	 * The group stays in orbit after all. Changes nothing if it wasn't launched.
	 */
	public void cancelLaunch(ShipGroup group) {
		states.put(group, new InOrbit(group, requireDeparturePlanet(group)));
	}

	public void enterHyperspace(ShipGroup group) {
		Launched state = require(group, Launched.class);
		states.put(group, new InHyperspace(group, state.origin(), state.destination(), state.origin().coordinates()));
	}

	/**
	 * One turn of travel through hyperspace, at the speed of the group's fleet if it is in one. The group goes
	 * into orbit if it reaches its destination.
	 */
	public void move(ShipGroup group, GalaxyMap map) {
		InHyperspace state = require(group, InHyperspace.class);
		double speed = travelSpeed(group);
		if (state.arrivesThisTurn(map, speed)) {
			arrive(group);
		} else {
			states.put(group, state.moved(map, speed));
		}
	}

	public void arrive(ShipGroup group) {
		InHyperspace state = require(group, InHyperspace.class);
		states.put(group, new InOrbit(group, state.destination()));
	}

	public void transfer(ShipGroup group) {
		Launched state = require(group, Launched.class);
		states.put(group, new InTransfer(group, state.origin(), state.destination()));
	}

	public void completeTransfer(ShipGroup group) {
		InTransfer state = require(group, InTransfer.class);
		states.put(group, new Launched(group, state.origin(), state.destination()));
	}

	/**
	 * A group already in upgrade stays there, so it can be upgraded several times in a turn.
	 */
	public void upgrade(ShipGroup group) {
		Planet planet = stationedAt(group)
				.orElseThrow(() -> new IllegalStateException("Ship group %s must be in orbit or in upgrade".formatted(group)));
		states.put(group, new InUpgrade(group, planet));
	}

	public void completeUpgrade(ShipGroup group) {
		InUpgrade state = require(group, InUpgrade.class);
		states.put(group, new InOrbit(group, state.planet()));
	}

	/**
	 * Some ships form a new group, in the same state and place as the group they leave, but in no fleet.
	 */
	public void split(ShipGroup group, int ships, ShipGroupId newId) {
		ShipGroupState state = require(group, ShipGroupState.class);
		if (findById(newId).isPresent()) {
			throw new IllegalArgumentException("There already is a ship group %s".formatted(newId));
		}
		ShipGroup separated = group.splitOff(ships, newId);
		states.put(separated, state.sameFor(separated));
	}

	/**
	 * Another group takes the place of this one, in the same state but in no fleet.
	 */
	public void replace(ShipGroup group, ShipGroup replacement) {
		ShipGroupState state = require(group, ShipGroupState.class);
		remove(group);
		states.put(replacement, state.sameFor(replacement));
	}

	/**
	 * Whether {@link #joinEqual} would change anything.
	 */
	public boolean hasEqual(Race owner) {
		List<ShipGroupState> own = states.values().stream().filter(state -> state.group().owner().equals(owner)).toList();
		return IntStream.range(0, own.size())
				.anyMatch(i -> own.subList(0, i).stream().anyMatch(earlier -> areEqual(earlier, own.get(i))));
	}

	private boolean areEqual(ShipGroupState one, ShipGroupState other) {
		return one.isSamePlaceAs(other) && fleetOf(one.group()).equals(fleetOf(other.group())) && one.group().hasSameShipsAs(other.group());
	}

	/**
	 * Joins the race's groups that have the same ships in the same place and fleet. Each joins the earliest such
	 * group, which keeps its ID. Port of OpenGS's {@code Race.concateGroups}.
	 */
	public void joinEqual(Race owner) {
		List<ShipGroupState> kept = new ArrayList<>();
		for (ShipGroupState state : List.copyOf(states.values())) {
			if (!state.group().owner().equals(owner)) {
				continue;
			}
			Optional<ShipGroupState> equal = kept.stream()
					.filter(earlier -> areEqual(earlier, state))
					.findFirst();
			if (equal.isPresent()) {
				equal.get().group().join(state.group());
				remove(state.group());
			} else {
				kept.add(state);
			}
		}
	}

	/**
	 * Ships destroyed in battle, which only groups in orbit take part in. A group that loses all its
	 * ships is gone.
	 */
	public void lose(ShipGroup group, int ships) {
		require(group, InOrbit.class);
		if (ships == group.groupSize()) {
			remove(group);
		} else {
			group.loseShips(ships);
		}
	}

	/**
	 * All ships of the race are gone, wherever they are.
	 */
	public void removeAllOf(Race owner) {
		states.keySet().removeIf(group -> group.owner().equals(owner));
		fleets.removeAllOf(owner);
	}

	/**
	 * The group is gone, and no longer part of a fleet.
	 */
	public void remove(ShipGroup group) {
		states.remove(group);
		fleets.leave(group);
	}

	// --- fleets ------------------------------------------------------------

	/**
	 * The group joins the fleet of its race with this name, which is new if there is none yet. It leaves the
	 * fleet it was in.
	 *
	 * @throws IllegalStateException if the fleet is somewhere else, or on another way
	 */
	public void joinFleet(ShipGroup group, String name) {
		requireCanJoinFleet(group, name);
		if (states.get(group) instanceof InHyperspace) {
			// gets rid of rounding errors, so that they arrive in the same turn
			inFleet(group.owner(), name).findFirst().ifPresent(member -> states.put(group, states.get(member).sameFor(group)));
		}
		fleets.join(group, name);
	}

	/**
	 * Changes nothing.
	 *
	 * @throws IllegalStateException if the fleet is somewhere else, or on another way
	 */
	public void requireCanJoinFleet(ShipGroup group, String name) {
		ShipGroupState state = require(group, ShipGroupState.class);
		inFleet(group.owner(), name).findFirst().ifPresent(member -> {
			boolean samePlanet = stationedAt(group).isPresent() && stationedAt(group).equals(stationedAt(member));
			if (!samePlanet && !states.get(member).isSamePlaceAs(state)) {
				throw new IllegalStateException("Ship group %s isn't where fleet %s is".formatted(group.label(), name));
			}
		});
	}

	/**
	 * Changes nothing if the group is in no fleet.
	 */
	public void leaveFleet(ShipGroup group) {
		fleets.leave(group);
	}

	/**
	 * The groups of a fleet, which are always at the same place.
	 *
	 * @throws IllegalArgumentException if the race has no such fleet
	 */
	public List<ShipGroup> fleet(Race owner, String name) {
		List<ShipGroup> groups = inFleet(owner, name).toList();
		if (groups.isEmpty()) {
			throw new IllegalArgumentException("Race %s has no fleet %s".formatted(owner.raceId().value(), name));
		}
		return groups;
	}

	public boolean hasFleet(Race owner, String name) {
		return inFleet(owner, name).findAny().isPresent();
	}

	/**
	 * The name of the fleet the group is in.
	 */
	public Optional<String> fleetOf(ShipGroup group) {
		return fleets.nameFor(group);
	}

	private Stream<ShipGroup> inFleet(Race owner, String name) {
		return states.keySet().stream().filter(group -> fleets.contains(owner, name, group));
	}

	/**
	 * A fleet is as fast as its slowest group.
	 */
	public double travelSpeed(ShipGroup group) {
		return fleetOf(group)
				.map(name -> inFleet(group.owner(), name).mapToDouble(ShipGroup::speed).min().orElseThrow())
				.orElseGet(group::speed);
	}

	// --- queries -----------------------------------------------------------

	/**
	 * Every ship group in the game, wherever it is. The list doesn't change when one leaves.
	 */
	public List<ShipGroupState> all() {
		return List.copyOf(states.values());
	}

	public List<InOrbit> orbiting() {
		return all(InOrbit.class);
	}

	public Optional<Planet> findPlanet(ShipGroup shipGroup) {
		return Optional.ofNullable(states.get(shipGroup))
				.filter(InOrbit.class::isInstance)
				.map(InOrbit.class::cast)
				.map(InOrbit::planet);
	}

	/**
	 * The planet whose services the group can use: the one it orbits or is being upgraded at.
	 */
	public Optional<Planet> stationedAt(ShipGroup shipGroup) {
		return findPlanet(shipGroup)
				.or(() -> upgrading().stream()
						.filter(state -> state.group().equals(shipGroup))
						.map(InUpgrade::planet)
						.findFirst());
	}

	/**
	 * The planet the group can still exchange cargo with: also the one it is about to leave.
	 */
	public Optional<Planet> planetInReach(ShipGroup shipGroup) {
		return stationedAt(shipGroup).or(() -> launchedFrom(shipGroup));
	}

	/**
	 * The planet the group starts from if it is sent: it orbits this planet, or was launched there this turn.
	 */
	public Optional<Planet> departurePlanet(ShipGroup shipGroup) {
		return findPlanet(shipGroup).or(() -> launchedFrom(shipGroup));
	}

	private Optional<Planet> launchedFrom(ShipGroup shipGroup) {
		return launched().stream()
				.filter(state -> state.group().equals(shipGroup))
				.map(Launched::origin)
				.findFirst();
	}

	public List<ShipGroup> atPlanet(Planet planet) {
		return all(InOrbit.class)
				.stream()
				.filter(state -> state.planet().equals(planet))
				.map(InOrbit::group)
				.toList();
	}

	public List<Launched> launched() {
		return all(Launched.class);
	}

	public List<InHyperspace> inHyperspace() {
		return all(InHyperspace.class);
	}

	public List<InTransfer> transferring() {
		return all(InTransfer.class);
	}

	public List<InUpgrade> upgrading() {
		return all(InUpgrade.class);
	}

	// --- helpers -----------------------------------------------------------

	private Planet requireDeparturePlanet(ShipGroup group) {
		return departurePlanet(group)
				.orElseThrow(() -> new IllegalStateException("Ship group %s must be in orbit or launched".formatted(group)));
	}

	private <T extends ShipGroupState> T require(ShipGroup group, Class<T> type) {
		ShipGroupState current = states.get(group);
		if (!type.isInstance(current)) {
			throw new IllegalStateException("Ship group %s must be %s but is %s"
					.formatted(group, type.getSimpleName(),
							current == null ? "unknown" : current.getClass().getSimpleName()));
		}
		return type.cast(current);
	}

	private <T extends ShipGroupState> List<T> all(Class<T> type) {
		return states.values().stream()
				.filter(type::isInstance)
				.map(type::cast)
				.toList();
	}

	/**
	 * Whether exactly this group is in the game, not one that is already gone.
	 */
	public boolean contains(ShipGroup group) {
		return states.containsKey(group);
	}

	/**
	 * Whether the race has any ships, wherever they are.
	 */
	public boolean containsAnyOf(Race owner) {
		return states.keySet().stream().anyMatch(group -> group.owner().equals(owner));
	}

	/**
	 * Whether the race has ships of this type, wherever they are.
	 */
	public boolean contains(Race owner, ShipType type) {
		return states.keySet().stream()
				.anyMatch(group -> group.owner().equals(owner) && group.type().equals(type));
	}

	/**
	 * The race has given a ship type another name, which counts for all its ships of this type.
	 */
	public void renameType(Race owner, ShipType type, String newName) {
		states.keySet().stream()
				.filter(group -> group.owner().equals(owner) && group.type().equals(type))
				.forEach(group -> group.renameType(newName));
	}

	public int size() {
		return states.size();
	}

	public Optional<ShipGroup> findById(ShipGroupId shipGroupId) {
		return states.keySet().stream().filter(group -> group.shipGroupId().equals(shipGroupId)).findFirst();
	}

	public void serializeTo(ArrayNode target) {
		states.values().forEach(state -> {
			ObjectNode json = target.addObject();
			state.serializeTo(json);
			fleetOf(state.group()).ifPresent(name -> json.put("fleetId", name));
		});
	}
}
