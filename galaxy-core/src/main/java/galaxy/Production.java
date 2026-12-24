package galaxy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.cargo.Materials;

public interface Production {

	void produce();

	Materials cancel();

	ProductionStage stage();

	/**
	 * Writes the kind of production and its progress. The planet is written by
	 * {@link galaxy.context.Productions}.
	 */
	void serializeTo(ObjectNode target);
}
