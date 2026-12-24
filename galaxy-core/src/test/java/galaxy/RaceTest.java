package galaxy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RaceTest {

	@Test
	void should_return_declared_peace() {
		Race foo = new Race("foo");
		Race bar = new Race("bar");

		foo.declarePeaceTo(bar);
		assertEquals(Diplomacy.PEACE, foo.statusWith(bar));
		assertEquals(Diplomacy.WAR, bar.statusWith(foo));

		bar.declarePeaceTo(foo);
		assertEquals(Diplomacy.PEACE, bar.statusWith(foo));

		foo.declareWarTo(bar);
		assertEquals(Diplomacy.WAR, foo.statusWith(bar));
		assertEquals(Diplomacy.PEACE, bar.statusWith(foo));
	}

	@Test
	void default_diplomacy_state_is_war() {
		Race foo = new Race("foo");
		Race bar = new Race("bar");

		assertEquals(Diplomacy.WAR, foo.statusWith(bar));
	}

	@Test
	void war_and_peace_should_be_the_same_everywhere() {
		Race foo = new Race("foo");
		Race bar = new Race("bar");
		for (Planet planet : List.of(Fixtures.developedPlanet(foo), Fixtures.developedPlanet(bar), Fixtures.emptyPlanet())) {
			foo.declareWarTo(bar);
			assertTrue(foo.atWarWith(bar, planet));
			foo.declarePeaceTo(bar);
			assertFalse(foo.atWarWith(bar, planet));
		}

		foo.declareWarTo(bar);
		assertTrue(foo.atWarWith(bar));
		foo.declarePeaceTo(bar);
		assertFalse(foo.atWarWith(bar));
	}

	@Test
	void guard_should_be_at_war_only_at_its_own_planets() {
		Race guard = new Race("guard");
		Race other = new Race("other");
		guard.declare(Diplomacy.GUARD, other);

		assertTrue(guard.atWarWith(other, Fixtures.developedPlanet(guard)));
		assertFalse(guard.atWarWith(other, Fixtures.developedPlanet(other)));
		assertFalse(guard.atWarWith(other, Fixtures.emptyPlanet()));
		assertFalse(guard.atWarWith(other));
	}

	@Test
	void guard_should_change_to_peace_and_to_war() {
		Race foo = new Race("foo");
		Race bar = new Race("bar");

		foo.declare(Diplomacy.GUARD, bar);
		foo.declarePeaceTo(bar);
		assertEquals(Diplomacy.PEACE, foo.statusWith(bar));

		foo.declare(Diplomacy.GUARD, bar);
		foo.declareWarTo(bar);
		assertEquals(Diplomacy.WAR, foo.statusWith(bar));
	}

	@Test
	void should_never_be_at_war_with_itself() {
		Race foo = new Race("foo");

		foo.declareWarTo(foo);
		foo.declare(Diplomacy.GUARD, foo);

		assertEquals(Diplomacy.PEACE, foo.statusWith(foo));
		assertFalse(foo.atWarWith(foo));
		assertFalse(foo.atWarWith(foo, Fixtures.developedPlanet(foo)));
	}

}
