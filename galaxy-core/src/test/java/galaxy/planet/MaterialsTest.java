package galaxy.planet;

import galaxy.cargo.Capital;
import galaxy.cargo.Materials;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MaterialsTest {

	@Test
	void test_cannot_withdraw_too_much() {
		Materials materials = new Materials(100.0);
		assertThrows(IllegalArgumentException.class, () -> materials.without(new Materials(200.0)));
	}

	@Test
	void test_withdraw_materials() {
		Materials materials = new Materials(100.0);

		assertEquals(new Materials(70.0), materials.without(new Materials(30.0)));
		assertEquals(new Materials(100.0), materials);
	}

	@Test
	void test_add_materials() {
		Materials materials = new Materials();

		assertEquals(new Materials(100.0), materials.add(new Materials(100.0)));
		assertEquals(new Materials(0.0), materials);
	}

	@Test
	void should_reject_other_cargo_and_negative_quantity() {
		assertThrows(IllegalArgumentException.class, () -> new Materials().add(new Capital(1.0)));
		assertThrows(IllegalArgumentException.class, () -> new Materials(-1.0));
	}

}
