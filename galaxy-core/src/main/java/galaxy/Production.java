package galaxy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.cargo.Materials;

public interface Production {

	void produce();

	/**
	 * Whether this is the planet the production was made for.
	 */
	boolean worksAt(Planet planet);

	/**
	 * Gives up the unfinished work and returns its materials. A cancelled production can be started
	 * again, from nothing.
	 */
	Materials cancel();

	ProductionStage stage();

	/**
	 * Writes the kind of production and its progress. The planet is written by
	 * {@link galaxy.context.Productions}.
	 */
	void serializeTo(ObjectNode target);
}
