package galaxy;

import galaxy.cargo.Materials;

public interface Production {

	void produce();

	Materials cancel();

	ProductionStage stage();

}
