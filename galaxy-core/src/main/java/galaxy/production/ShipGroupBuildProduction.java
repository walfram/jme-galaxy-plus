package galaxy.production;

import com.fasterxml.jackson.databind.JsonNode;
import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.cargo.Materials;
import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;

public final class ShipGroupBuildProduction implements Production {

	private static final double COST = 10.0;

	private final Planet planet;
	private final ShipType shipType;

	private double massFromPrevTurn;

	public ShipGroupBuildProduction(Planet planet, ShipType shipType) {
		this.planet = planet;
		this.shipType = shipType;
	}

	public ShipGroupBuildProduction(JsonNode src, Planets planets) {
		this(
				planets.findById(new PlanetId(src)),
				planets.findById(new PlanetId(src)).owner().orElseThrow().shipType(src.required("target").asText())
		);
	}

	@Override
	public void produce(GameContext context) {
		double produced = planet.manufacture(COST) + massFromPrevTurn;
		double shipMass = shipType.mass();
		int count = (int) Math.floor(produced / shipMass);
		massFromPrevTurn = Math.max(0.0, produced - shipMass * (double) count);

		if (count > 0) {
			Race owner = planet.owner().orElseThrow();
			ShipGroup shipGroup = new ShipGroup(owner, shipType, count, shipType.fitted(owner.techLevels()));
			context.shipGroups().orbit(shipGroup, planet);
		}
	}

	@Override
	public Materials cancel() {
		return new Materials(massFromPrevTurn);
	}
}
