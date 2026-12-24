package galaxy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScienceTest {

	@Test
	void should_refuse_science_without_a_positive_ratio() {
		shouldRefuse(Map.of());
		shouldRefuse(Map.of(Tech.ENGINES, 0.0, Tech.CARGO, 0.0));
	}

	@Test
	void should_refuse_ratios_out_of_range() {
		shouldRefuse(Map.of(Tech.ENGINES, 1.0, Tech.CARGO, -0.1));
		shouldRefuse(Map.of(Tech.ENGINES, 1_000_000_001.0));
		shouldRefuse(Map.of(Tech.ENGINES, Double.NaN));
	}

	@Test
	void should_allow_a_zero_ratio_next_to_a_positive_one() {
		assertDoesNotThrow(() -> new Science("test", Map.of(Tech.ENGINES, 1.0, Tech.CARGO, 0.0)));
	}

	private void shouldRefuse(Map<Tech, Double> ratios) {
		assertThrows(IllegalArgumentException.class, () -> new Science("test", ratios));
	}

}
