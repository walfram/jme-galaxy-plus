package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import common.ValidAmount;
import common.JsonNumber;

public record IndustryOf(double value) implements Industry {
	public IndustryOf {
		value = new ValidAmount("Industry", value).value();
	}

	public IndustryOf(JsonNode src) {
		this(new JsonNumber(src, "industry").amountOrZero());
	}

	public IndustryOf() {
		this(0.0);
	}
}
