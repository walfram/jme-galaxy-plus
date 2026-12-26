package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import common.ValidAmount;
import common.JsonNumber;

public record PopulationOf(double value) implements Population {
	public PopulationOf {
		value = new ValidAmount("Population", value).value();
	}

	public PopulationOf(JsonNode src) {
		this(new JsonNumber(src, "population").amountOrZero());
	}

	public PopulationOf() {
		this(0.0);
	}
}
