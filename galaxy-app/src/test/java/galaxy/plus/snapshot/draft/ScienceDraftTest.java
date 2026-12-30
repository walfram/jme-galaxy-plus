package galaxy.plus.snapshot.draft;

import galaxy.Science;
import galaxy.Tech;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScienceDraftTest {
	private final ScienceDraft mix = new ScienceDraft().named("Mix");

	@Test
	void should_start_with_the_same_share_for_every_tech() {
		assertEquals(Optional.empty(), mix.problem());
		assertEquals(new Science("Mix", Map.of(Tech.ENGINES, 1.0, Tech.WEAPONS, 1.0, Tech.SHIELDS, 1.0, Tech.CARGO, 1.0)), mix.science());
	}

	@Test
	void should_say_what_is_wrong() {
		assertEquals(Optional.of("Type a name first"), new ScienceDraft().problem());
		assertEquals(Optional.of("Shields must be a number, such as 0 or 2.5"), mix.with(Tech.SHIELDS, "-1").problem());
		assertEquals(Optional.of("Shields must be a number, such as 0 or 2.5"), mix.with(Tech.SHIELDS, "").problem());
		assertEquals(Optional.of("Give at least one tech a share above 0"), new ScienceDraft("Mix", Map.of(Tech.CARGO, "0.0")).problem());
	}

	@Test
	void should_change_a_share_but_not_below_nothing() {
		assertEquals("3.5", mix.with(Tech.CARGO, " 2.5 ").changed(Tech.CARGO, 1).text(Tech.CARGO));
		assertEquals("0", mix.with(Tech.CARGO, "0.5").changed(Tech.CARGO, -1).text(Tech.CARGO));
		assertEquals("1", mix.with(Tech.CARGO, "much").changed(Tech.CARGO, 1).text(Tech.CARGO));
	}

	@Test
	void should_copy_the_shares_but_not_the_name() {
		ScienceDraft copy = new ScienceDraft(new Science("War", Map.of(Tech.WEAPONS, 2.0, Tech.SHIELDS, 0.5)));

		assertEquals("", copy.name());
		assertEquals("0", copy.text(Tech.ENGINES));
		assertEquals("2", copy.text(Tech.WEAPONS));
		assertEquals("0.5", copy.text(Tech.SHIELDS));
	}
}
