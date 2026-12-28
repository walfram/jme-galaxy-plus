package galaxy.production;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.Product;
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
		planet.unloadMaterials(new Materials(expected()));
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
	public double expected() {
		return planet.effort().value() * planet.resources().value();
	}

	@Override
	public Product product() {
		return new Product.RawMaterials();
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.put("type", "MATERIALS");
	}
}
