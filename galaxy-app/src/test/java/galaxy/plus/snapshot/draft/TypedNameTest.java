package galaxy.plus.snapshot.draft;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TypedNameTest {

	@Test
	void should_not_count_spaces_around_it() {
		TypedName name = new TypedName("  New Home " + " ".repeat(15));

		assertEquals("New Home", name.value());
		assertEquals(Optional.empty(), name.problem());
	}

	@Test
	void should_say_what_is_wrong() {
		assertEquals(Optional.empty(), new TypedName("x".repeat(15)).problem());
		assertEquals(Optional.of("Type a name first"), new TypedName("  ").problem());
		assertEquals(Optional.of("A name can have at most 15 characters"), new TypedName("x".repeat(16)).problem());
		assertEquals(Optional.of("A name can only have English letters, digits and common signs"), new TypedName("\u041a\u0440\u0435\u0439").problem());
	}
}
