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
	 * Whether the race can run this production. Most are open to every race, but a ship type or a
	 * science must be defined by the race first.
	 */
	default boolean availableTo(Race race) {
		return true;
	}

	/**
	 * Gives up the unfinished work and returns its materials. A cancelled production can be started
	 * again, from nothing.
	 */
	Materials cancel();

	ProductionStage stage();

	Product product();

	/**
	 * How much of the product {@link #produce} would make now: units of goods, levels of a tech or science, or
	 * mass of ships, with that of an unfinished one. Changes nothing.
	 */
	double expected();

	/**
	 * Writes the kind of production and its progress. The planet is written by
	 * {@link galaxy.context.Productions}.
	 */
	void serializeTo(ObjectNode target);
}
