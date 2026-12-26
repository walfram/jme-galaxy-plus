package common;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * A field of a JSON object that must hold a number. Jackson's own {@code asDouble()} quietly reads anything
 * else as 0.
 */
public final class JsonNumber {
	private static final int LONGEST_EXTRACT = 200;

	private final JsonNode parent;
	private final String name;

	public JsonNumber(JsonNode parent, String name) {
		this.parent = parent;
		this.name = name;
	}

	/**
	 * @throws IllegalArgumentException if the field is missing or isn't a finite number
	 */
	public double value() {
		JsonNode field = parent.required(name);
		if (!field.isNumber() || !Double.isFinite(field.doubleValue())) {
			throw wrong("a number", field);
		}
		return field.doubleValue();
	}

	/**
	 * A number that can't be negative.
	 *
	 * @throws IllegalArgumentException if the field is missing or isn't such a number
	 */
	public double amount() {
		double value = value();
		if (value < 0.0) {
			throw wrong("a number from 0", parent.required(name));
		}
		return value;
	}

	/**
	 * The same, but 0 if the field is missing.
	 */
	public double amountOrZero() {
		return parent.has(name) ? amount() : 0.0;
	}

	/**
	 * @throws IllegalArgumentException if the field is missing or isn't a whole number
	 */
	public int whole() {
		JsonNode field = parent.required(name);
		if (!field.isIntegralNumber() || !field.canConvertToInt()) {
			throw wrong("a whole number", field);
		}
		return field.intValue();
	}

	/**
	 * The same, but the given number if the field is missing.
	 */
	public int wholeOr(int missing) {
		return parent.has(name) ? whole() : missing;
	}

	private IllegalArgumentException wrong(String expected, JsonNode found) {
		String where = parent.toString();
		return new IllegalArgumentException("%s must be %s, but is %s in %s".formatted(name, expected, found,
				where.length() > LONGEST_EXTRACT ? where.substring(0, LONGEST_EXTRACT) + "..." : where));
	}
}
