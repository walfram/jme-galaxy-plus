package galaxy.production;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;
import galaxy.Planet;
import galaxy.Product;
import galaxy.Production;
import galaxy.ProductionStage;
import galaxy.Tech;
import galaxy.context.Planets;
import galaxy.cargo.Materials;
import galaxy.planet.PlanetId;

public final class ResearchTechProduction implements Production {

	private final Planet planet;
	private final Tech tech;

	public ResearchTechProduction(Planet planet, Tech tech) {
		this.planet = planet;
		this.tech = tech;
	}

	public ResearchTechProduction(JsonNode src, Planets planets) {
		this(
				planets.findById(new PlanetId(src)),
				Tech.valueOf(src.required("target").asText())
		);
	}

	@Override
	public void produce() {
		planet.owner().orElseThrow().research(tech, expected());
	}

	@Override
	public boolean worksAt(Planet other) {
		return planet.equals(other);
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
	public double expected() {
		return planet.effort().value() / GalaxyConstants.TECH_COST;
	}

	@Override
	public Product product() {
		return new Product.TechLevelsOf(tech);
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.put("type", "TECH");
		target.put("target", tech.name());
	}
}
