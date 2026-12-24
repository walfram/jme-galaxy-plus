package galaxy.production;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;
import galaxy.Planet;
import galaxy.Production;
import galaxy.ProductionStage;
import galaxy.Race;
import galaxy.Science;
import galaxy.cargo.Materials;

public final class ResearchScienceProduction implements Production {

	private final Planet planet;
	private final Science science;

	public ResearchScienceProduction(Planet planet, Science science) {
		this.planet = planet;
		this.science = science;
	}

	@Override
	public void produce() {
		double levels = planet.effort().value() / GalaxyConstants.TECH_COST;
		science.research(planet.owner().orElseThrow(), levels);
	}

	@Override
	public boolean worksAt(Planet other) {
		return planet.equals(other);
	}

	@Override
	public boolean availableTo(Race race) {
		return race.sciences().contains(science);
	}

	public boolean researches(Science other) {
		return science.equals(other);
	}

	@Override
	public Materials cancel() {
		return new Materials();
	}

	@Override
	public ProductionStage stage() {
		return ProductionStage.RESEARCH;
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.put("type", "SCIENCE");
		target.put("target", science.name());
	}
}
