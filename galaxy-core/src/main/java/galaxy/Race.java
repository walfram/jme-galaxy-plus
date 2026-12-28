package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.race.QuitCountdown;
import galaxy.race.RaceId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

import java.util.Objects;

public final class Race {
	private final RaceId raceId;
	private final ShipTypes shipTypes;
	private final Relations relations;
	private final Sciences sciences;

	private TechLevels techLevels;
	private boolean gaveOrders;
	private boolean autoUnload;
	private QuitCountdown quitCountdown;
	private RaceId votesFor;

	public Race(RaceId raceId, TechLevels techLevels, ShipTypes shipTypes, Sciences sciences, Relations relations, boolean gaveOrders, boolean autoUnload, QuitCountdown quitCountdown, RaceId votesFor) {
		this.raceId = raceId;
		this.techLevels = techLevels;
		this.shipTypes = shipTypes;
		this.sciences = sciences;
		this.relations = relations;
		this.gaveOrders = gaveOrders;
		this.autoUnload = autoUnload;
		this.quitCountdown = quitCountdown;
		this.votesFor = votesFor;
	}

	public Race(RaceId raceId, TechLevels techLevels, ShipTypes shipTypes) {
		this(raceId, techLevels, shipTypes, new Sciences(), new Relations(), false, false, new QuitCountdown(), raceId);
	}

	public Race(String raceId, JsonNode src) {
		this(
				new RaceId(raceId),
				new TechLevels(src.required("techLevels")),
				new ShipTypes(src.required("shipTypes")),
				new Sciences(src.path("sciences")),
				new JsonRelations(src).parse(),
				src.path("gaveOrders").asBoolean(),
				src.path("autoUnload").asBoolean(),
				new QuitCountdown(src),
				new RaceId(src.path("votesFor").asText(raceId))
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
		return equals(other) ? Diplomacy.PEACE : relations.statusWith(other.raceId());
	}

	/**
	 * Whether this race attacks the other away from any planet, where there is nothing to guard.
	 */
	public boolean atWarWith(Race other) {
		return statusWith(other) == Diplomacy.WAR;
	}

	/**
	 * Whether this race attacks the other at the planet. It guards only its own planets.
	 */
	public boolean atWarWith(Race other, Planet planet) {
		return switch (statusWith(other)) {
			case WAR -> true;
			case PEACE -> false;
			case GUARD -> planet.owner().filter(this::equals).isPresent();
		};
	}

	/**
	 * Changes how this race treats the other. Does nothing if the other is this race itself.
	 */
	public void declare(Diplomacy diplomacy, Race other) {
		if (!equals(other)) {
			relations.declare(other.raceId(), diplomacy);
		}
	}

	public void declarePeaceTo(Race other) {
		declare(Diplomacy.PEACE, other);
	}

	public void declareWarTo(Race other) {
		declare(Diplomacy.WAR, other);
	}

	/**
	 * Remembers that the race's player gave an order this turn, and so is still playing.
	 */
	public void noteOrder() {
		gaveOrders = true;
		quitCountdown = quitCountdown.afterOrder();
	}

	/**
	 * The race's player is there, even without giving an order. A request to quit still holds.
	 */
	public void noteSignOfLife() {
		quitCountdown = quitCountdown.afterSignOfLife();
	}

	/**
	 * The race will leave the game in a few turns, unless its player gives another order.
	 */
	public void askToQuit() {
		quitCountdown = quitCountdown.afterRequest();
	}

	/**
	 * One more turn has started. Orders given for it have already set the countdown back.
	 */
	public void countDownToQuit() {
		quitCountdown = quitCountdown.afterTurn();
	}

	/**
	 * How long the race stays in the game without further orders, and why.
	 */
	public QuitCountdown quitCountdown() {
		return quitCountdown;
	}

	public void forgetOrders() {
		gaveOrders = false;
	}

	public boolean hasGivenOrders() {
		return gaveOrders;
	}

	/**
	 * Whether the race's ship groups unload by themselves at its own planets.
	 */
	public boolean unloadsAutomatically() {
		return autoUnload;
	}

	public void changeAutoUnload(boolean on) {
		autoUnload = on;
	}

	/**
	 * The race this one gives its votes to, which is itself unless its player decides otherwise.
	 */
	public RaceId votesFor() {
		return votesFor;
	}

	public void voteFor(Race other) {
		votesFor = other.raceId();
	}

	public Sciences sciences() {
		return sciences;
	}

	/**
	 * Writes everything but the ID, which is the key of this race in {@link galaxy.context.Races}.
	 */
	public void serializeTo(ObjectNode target) {
		techLevels.serializeTo(target.putObject("techLevels"));
		relations.serializeTo(target);
		shipTypes.serializeTo(target.putObject("shipTypes"));
		sciences.serializeTo(target.putObject("sciences"));
		target.put("gaveOrders", gaveOrders);
		target.put("autoUnload", autoUnload);
		quitCountdown.serializeTo(target);
		target.put("votesFor", votesFor.value());
	}
}
