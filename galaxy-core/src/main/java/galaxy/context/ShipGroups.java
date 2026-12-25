package galaxy.context;

import com.fasterxml.jackson.databind.node.ArrayNode;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.state.*;

import java.util.*;

public final class ShipGroups {

	private final Map<ShipGroup, ShipGroupState> states = new LinkedHashMap<>();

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
	 * One turn of travel through hyperspace. The group goes into orbit if it reaches its destination.
	 */
	public void move(ShipGroup group, GalaxyMap map) {
		InHyperspace state = require(group, InHyperspace.class);
		if (state.arrivesThisTurn(map)) {
			arrive(group);
		} else {
			states.put(group, state.moved(map));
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
	 * Some ships form a new group, in the same state and place as the group they leave.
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
	 * Joins the race's groups that have the same ships in the same place. Each joins the earliest such
	 * group, which keeps its ID. Port of OpenGS's {@code Race.concateGroups}.
	 */
	public void joinEqual(Race owner) {
		List<ShipGroupState> kept = new ArrayList<>();
		for (ShipGroupState state : List.copyOf(states.values())) {
			if (!state.group().owner().equals(owner)) {
				continue;
			}
			Optional<ShipGroupState> equal = kept.stream()
					.filter(earlier -> earlier.isSamePlaceAs(state) && earlier.group().hasSameShipsAs(state.group()))
					.findFirst();
			if (equal.isPresent()) {
				equal.get().group().join(state.group());
				states.remove(state.group());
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
			states.remove(group);
		} else {
			group.loseShips(ships);
		}
	}

	/**
	 * All ships of the race are gone, wherever they are.
	 */
	public void removeAllOf(Race owner) {
		states.keySet().removeIf(group -> group.owner().equals(owner));
	}

	// --- queries -----------------------------------------------------------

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

	public int size() {
		return states.size();
	}

	public Optional<ShipGroup> findById(ShipGroupId shipGroupId) {
		return states.keySet().stream().filter(group -> group.shipGroupId().equals(shipGroupId)).findFirst();
	}

	public void serializeTo(ArrayNode target) {
		states.values().forEach(state -> state.serializeTo(target.addObject()));
	}
}
