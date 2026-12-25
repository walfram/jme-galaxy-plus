package galaxy.planet;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;
import galaxy.cargo.Colonists;

public final class CappedPopulation implements Population {

	private double value;
	private Size size;

	public CappedPopulation(double value, Size size) {
		this.value = value;
		this.size = size;
	}

	public CappedPopulation(Size size) {
		this(0.0, size);
	}

	public CappedPopulation(Population other, Size size) {
		this(other.value(), size);
	}

	@Override
	public double value() {
		return Math.min(value, size.value());
	}

	public void add(Colonists colonists) {
		value += colonists.quantity() * GalaxyConstants.COLONISTS_PACK_RATIO;
	}

	public double colonistsValue() {
		return Math.max(0.0, (value - size.value()) / GalaxyConstants.COLONISTS_PACK_RATIO);
	}

	public Colonists remove(Colonists requested) {
		if (requested.quantity() > colonistsValue())
			throw new IllegalStateException("Cannot remove more colonists (%s) than are present (%s)".formatted(requested.quantity(), colonistsValue()));

		value -= requested.quantity() * GalaxyConstants.COLONISTS_PACK_RATIO;

		return new Colonists(requested.quantity());
	}

	/**
	 * Adds one turn of growth. Colonists above the planet's size don't add to it.
	 */
	public void grow() {
		value += value() * GalaxyConstants.POPULATION_GROWTH;
	}

	/**
	 * Whether anybody is left after bombing. Colonists count by their packed quantity, as in OpenGS.
	 */
	public boolean survives(double damage) {
		return value() > damage || colonistsValue() > damage;
	}

	/**
	 * Bombs kill colonists, up to the damage, and then as much of the population as well.
	 */
	public void kill(double damage) {
		value -= Math.min(damage, colonistsValue()) * GalaxyConstants.COLONISTS_PACK_RATIO;
		value -= Math.min(damage, value());
	}

	/**
	 * Nobody is left.
	 */
	public void clear() {
		value = 0.0;
	}

	/**
	 * The planet has become smaller, so it holds fewer people.
	 */
	public void shrinkTo(Size smaller) {
		size = smaller;
	}

	/**
	 * Writes the whole population, colonists included.
	 */
	public void serializeTo(ObjectNode target) {
		target.put("population", value);
	}
}
