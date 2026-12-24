package galaxy.production;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Production;
import galaxy.ProductionStage;
import galaxy.Science;
import galaxy.cargo.Materials;

public final class ResearchScienceProduction implements Production {

	private final Science science;

	public ResearchScienceProduction(Science science) {
		this.science = science;
	}

	@Override
	public void produce() {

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
