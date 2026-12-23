package galaxy.production;

import galaxy.Production;
import galaxy.Science;
import galaxy.cargo.Materials;

public final class ResearchScienceProduction implements Production {

	public ResearchScienceProduction(Science science) {}

	@Override
	public void produce() {

	}

	@Override
	public Materials cancel() {
		return new Materials();
	}
}
