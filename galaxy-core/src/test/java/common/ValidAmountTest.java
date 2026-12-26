package common;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ValidAmountTest {

	@ParameterizedTest
	@ValueSource(doubles = {-1.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
	void should_refuse_and_name_what_cannot_be(double value) {
		Exception refused = assertThrows(IllegalArgumentException.class, () -> new ValidAmount("Capital", value));

		assertTrue(refused.getMessage().startsWith("Capital"), refused.getMessage());
	}

	@ParameterizedTest
	@ValueSource(doubles = {0.0, 0.5})
	void should_accept_zero_and_more(double value) {
		assertEquals(value, new ValidAmount("Capital", value).value());
	}
}
