package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import galaxy.race.RaceId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class Race {
	private final RaceId raceId;
	private final ShipTypes shipTypes;

	// TODO change to Set<RaceId> - if in set - then PEACE
	private final Map<RaceId, Diplomacy> diplomacy = new HashMap<>();
	private final Sciences sciences = new Sciences();

	private TechLevels techLevels;

	public Race(RaceId raceId, TechLevels techLevels, ShipTypes shipTypes) {
		this.raceId = raceId;
		this.techLevels = techLevels;
		this.shipTypes = shipTypes;
	}

	public Race(String raceId, JsonNode src) {
		this(
				new RaceId(raceId),
				new TechLevels(src.required("techLevels")),
				new ShipTypes(src.required("shipTypes"))
		);
	}

	@Override
	public boolean equals(Object other) {
		if (other == null)
			return false;

		if (!Race.class.isAssignableFrom(other.getClass()))
			return false;

		Race that = (Race) other;
		return this.raceId.equals(that.raceId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(raceId);
	}

	public Race(String raceId) {
		this(new RaceId(raceId), new TechLevels(), new ShipTypes());
	}

	@Override
	public String toString() {
		return "Race(id=%s, techLevels=%s, shipTypes=%d)".formatted(raceId, techLevels, shipTypes.size());
	}

	public RaceId raceId() {
		return raceId;
	}

	public ShipType shipType(String shipTypeName) {
		return shipTypes.findByName(shipTypeName);
	}

	public ShipTypes shipTypes() {
		return shipTypes;
	}

	public TechLevels techLevels() {
		return techLevels;
	}

	public void research(Tech tech, double delta) {
		techLevels = techLevels.upgradedBy(tech, delta);
	}

	public Diplomacy statusWith(Race other) {
		return diplomacy.getOrDefault(other.raceId(), Diplomacy.WAR);
	}

	public void declarePeaceTo(Race other) {
		diplomacy.put(other.raceId(), Diplomacy.PEACE);
	}

	public void declareWarTo(Race other) {
		diplomacy.remove(other.raceId());
	}

	public Sciences sciences() {
		return sciences;
	}
}
