package galaxy.production;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonNumber;
import galaxy.GalaxyConstants;
import galaxy.Planet;
import galaxy.Product;
import galaxy.Production;
import galaxy.ProductionStage;
import galaxy.Race;
import galaxy.cargo.Materials;
import galaxy.context.Planets;
import galaxy.context.ShipGroups;
import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;

public final class ShipGroupBuildProduction implements Production {

	private final Planet planet;
	private final ShipType shipType;
	private final ShipGroups shipGroups;

	private double massFromPrevTurn;

	private ShipGroupBuildProduction(Planet planet, ShipType shipType, ShipGroups shipGroups, double massFromPrevTurn) {
		this.planet = planet;
		this.shipType = shipType;
		this.shipGroups = shipGroups;
		this.massFromPrevTurn = massFromPrevTurn;
	}

	public ShipGroupBuildProduction(Planet planet, ShipType shipType, ShipGroups shipGroups) {
		this(planet, shipType, shipGroups, 0.0);
	}

	public ShipGroupBuildProduction(JsonNode src, Planets planets, ShipGroups shipGroups) {
		this(
				planets.findById(new PlanetId(src)),
				planets.findById(new PlanetId(src)).owner().orElseThrow().shipType(src.required("target").asText()),
				shipGroups,
				new JsonNumber(src, "excess").amountOrZero()
		);
	}

	@Override
	public void produce() {
		double produced = planet.manufacture(GalaxyConstants.SHIP_COST, GalaxyConstants.SHIP_EFFORT_ALLOWANCE) + massFromPrevTurn;
		double shipMass = shipType.mass();
		int count = (int) Math.floor(produced / shipMass);
		massFromPrevTurn = Math.max(0.0, produced - shipMass * (double) count);

		if (count > 0) {
			Race owner = planet.owner().orElseThrow();
			ShipGroup shipGroup = new ShipGroup(owner, shipType, count, shipType.fitted(owner.techLevels()));
			shipGroups.orbit(shipGroup, planet);
		}
	}

	@Override
	public boolean worksAt(Planet other) {
		return planet.equals(other);
	}

	@Override
	public boolean availableTo(Race race) {
		return race.shipTypes().contains(shipType);
	}

	public boolean builds(ShipType other) {
		return shipType.equals(other);
	}

	@Override
	public Materials cancel() {
		Materials unfinished = new Materials(massFromPrevTurn);
		massFromPrevTurn = 0.0;
		return unfinished;
	}

	@Override
	public ProductionStage stage() {
		return ProductionStage.GOODS;
	}

	@Override
	public double expected() {
		return planet.manufacturable(GalaxyConstants.SHIP_COST, GalaxyConstants.SHIP_EFFORT_ALLOWANCE) + massFromPrevTurn;
	}

	@Override
	public Product product() {
		return new Product.ShipsOf(shipType);
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.put("type", "SHIPS");
		target.put("target", shipType.name());
		target.put("excess", massFromPrevTurn);
	}
}
