package galaxy.production;

import com.fasterxml.jackson.databind.JsonNode;
import galaxy.GalaxyConstants;
import galaxy.Planet;
import galaxy.Production;
import galaxy.ProductionStage;
import galaxy.Race;
import galaxy.context.Planets;
import galaxy.context.ShipGroups;
import galaxy.cargo.Materials;
import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;

public final class ShipGroupBuildProduction implements Production {

	private final Planet planet;
	private final ShipType shipType;
	private final ShipGroups shipGroups;

	private double massFromPrevTurn;

	public ShipGroupBuildProduction(Planet planet, ShipType shipType, ShipGroups shipGroups) {
		this.planet = planet;
		this.shipType = shipType;
		this.shipGroups = shipGroups;
	}

	public ShipGroupBuildProduction(JsonNode src, Planets planets, ShipGroups shipGroups) {
		this(
				planets.findById(new PlanetId(src)),
				planets.findById(new PlanetId(src)).owner().orElseThrow().shipType(src.required("target").asText()),
				shipGroups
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
	public Materials cancel() {
		return new Materials(massFromPrevTurn);
	}

	@Override
	public ProductionStage stage() {
		return ProductionStage.GOODS;
	}
}
