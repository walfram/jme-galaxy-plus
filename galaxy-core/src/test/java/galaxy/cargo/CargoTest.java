package galaxy.cargo;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CargoTest {

	private final List<Cargo> kinds = List.of(new Capital(2.0), new Colonists(2.0), new Materials(2.0));

	@Test
	void should_combine_cargo_of_the_same_kind() {
		assertEquals(Optional.of(new Capital(3.0)), new Capital(2.0).combinedWith(new Capital(1.0)));
		assertEquals(Optional.of(new Colonists(3.0)), new Colonists(2.0).combinedWith(new Colonists(1.0)));
		assertEquals(Optional.of(new Materials(3.0)), new Materials(2.0).combinedWith(new Materials(1.0)));
	}

	@Test
	void should_not_combine_different_kinds() {
		for (Cargo cargo : kinds) {
			for (Cargo other : kinds) {
				if (cargo != other) {
					assertEquals(Optional.empty(), cargo.combinedWith(other), cargo + " with " + other);
				}
			}
		}
	}

	@Test
	void should_combine_empty_cargo_with_everything() {
		for (Cargo cargo : kinds) {
			assertEquals(Optional.of(cargo), cargo.combinedWith(new EmptyCargo()));
			assertEquals(Optional.of(cargo), new EmptyCargo().combinedWith(cargo));
		}
		assertEquals(Optional.of(new EmptyCargo()), new EmptyCargo().combinedWith(new EmptyCargo()));
	}

}
