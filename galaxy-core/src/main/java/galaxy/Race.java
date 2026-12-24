package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.race.RaceId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class Race {
	private final RaceId raceId;
	private final ShipTypes shipTypes;

	/** Races this one is at peace with; it is at war with all others. */
	private final Set<RaceId> alliances;
	private final Sciences sciences;

	private TechLevels techLevels;

	public Race(RaceId raceId, TechLevels techLevels, ShipTypes shipTypes, Sciences sciences, List<RaceId> alliances) {
		this.raceId = raceId;
		this.techLevels = techLevels;
		this.shipTypes = shipTypes;
		this.sciences = sciences;
		this.alliances = new LinkedHashSet<>(alliances);
	}

	public Race(RaceId raceId, TechLevels techLevels, ShipTypes shipTypes) {
		this(raceId, techLevels, shipTypes, new Sciences(), List.of());
	}

	public Race(String raceId, JsonNode src) {
		this(
				new RaceId(raceId),
				new TechLevels(src.required("techLevels")),
				new ShipTypes(src.required("shipTypes")),
				new Sciences(src.path("sciences")),
				src.path("alliances").valueStream().map(ally -> new RaceId(ally.asText())).toList()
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
		return alliances.contains(other.raceId()) ? Diplomacy.PEACE : Diplomacy.WAR;
	}

	public void declarePeaceTo(Race other) {
		alliances.add(other.raceId());
	}

	public void declareWarTo(Race other) {
		alliances.remove(other.raceId());
	}

	public Sciences sciences() {
		return sciences;
	}

	/**
	 * Writes everything but the ID, which is the key of this race in {@link galaxy.context.Races}.
	 */
	public void serializeTo(ObjectNode target) {
		techLevels.serializeTo(target.putObject("techLevels"));

		ArrayNode alliancesJson = target.putArray("alliances");
		alliances.forEach(ally -> alliancesJson.add(ally.value()));

		shipTypes.serializeTo(target.putObject("shipTypes"));
		sciences.serializeTo(target.putObject("sciences"));
	}
}
