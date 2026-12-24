package galaxy.planet;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.cargo.Capital;
import galaxy.cargo.Materials;

public final class CappedIndustry implements Industry {

	private double value;
	private final Population population;

	public CappedIndustry(Population population) {
		this(0.0, population);
	}

	public CappedIndustry(double value, Population population) {
		this.value = value;
		this.population = population;
	}

	public CappedIndustry(Industry other, Population population) {
		this(other.value(), population);
	}

	@Override
	public double value() {
		return Math.min(value, population.value());
	}

	public double capitalValue() {
		return Math.max(0.0, value - population.value());
	}

	public void add(Capital capital) {
		value += capital.quantity();
	}

	public Capital remove(Capital requested) {
		if (requested.quantity() > capitalValue())
			throw new IllegalArgumentException("Requested capital (%s) exceeds capital value (%s)".formatted(requested.quantity(), capitalValue()));

		value -= requested.quantity();

		return new Capital(requested.quantity());
	}

	/**
	 * Bombs destroy industry in use, up to the damage. Capital waiting to be used is safe, but takes the
	 * place of the industry lost.
	 *
	 * @return the materials left of what was destroyed
	 */
	public Materials destroy(double damage) {
		double destroyed = Math.min(damage, value());
		value -= destroyed;
		return new Materials(destroyed);
	}

	/**
	 * Nothing is left, not even capital.
	 */
	public void clear() {
		value = 0.0;
	}

	/**
	 * Writes the whole industry, capital included.
	 */
	public void serializeTo(ObjectNode target) {
		target.put("industry", value);
	}
}
