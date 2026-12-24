package galaxy.production;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.Production;
import galaxy.ProductionStage;
import galaxy.cargo.Materials;

public final class MaterialsProduction implements Production {
	private final Planet planet;

	public MaterialsProduction(Planet planet) {
		this.planet = planet;
	}

	@Override
	public void produce() {
		double effort = planet.effort().value();
		double resources = planet.resources().value();
		double produced = effort * resources;

		planet.unloadMaterials(new Materials(produced));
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
		return ProductionStage.GOODS;
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.put("type", "MATERIALS");
	}
}
