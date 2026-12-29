package galaxy.plus.saving;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.EmptyCargo;
import galaxy.context.GameContext;
import galaxy.order.NamePlanet;
import galaxy.order.ScrapPartOfGroup;
import galaxy.phase.StandardTurn;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.GameOptions;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UndoHistoryTest {
	private static final ShipType MICE = new ShipType("Mice", new Engines(1.0));
	private static final ShipGroupId SHIPS = new ShipGroupId("ships");

	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final UndoHistory history = new UndoHistory();
	private PlayedGame played = new PlayedGame(generated.start(), generated.player());

	@Test
	void should_take_orders_back_one_by_one() {
		race().shipTypes().add(MICE);
		game().shipGroups().orbit(new ShipGroup(SHIPS, race(), MICE, 5, new TechLevels(), new EmptyCargo()), home());
		ObjectNode start = saved();
		scrap(2);
		ObjectNode between = saved();
		scrap(3);
		assertTrue(game().shipGroups().findById(SHIPS).isEmpty());

		assertEquals(Optional.of("scrapping 3"), history.last());
		played = history.takeBack().orElseThrow();
		assertEquals(between, saved());
		assertEquals(3, game().shipGroups().findById(SHIPS).orElseThrow().groupSize());

		played = history.takeBack().orElseThrow();
		assertEquals(start, saved());
		assertFalse(race().hasGivenOrders(), "As if there had been no orders at all");
		assertEquals(Optional.empty(), history.last());
		assertTrue(history.takeBack().isEmpty());
	}

	@Test
	void should_not_remember_refused_orders() {
		assertThrows(IllegalArgumentException.class, () -> give("a blank name", " "));

		assertEquals(Optional.empty(), history.last());
	}

	@Test
	void should_forget_the_orders_of_earlier_turns() {
		give("a name", "Earth");

		history.clear();

		assertTrue(history.takeBack().isEmpty());
	}

	/**
	 * Otherwise, looking what an order does would change the game.
	 */
	@Test
	void should_play_on_as_without_the_order() {
		PlayedGame other = new PlayedGame(generated.start(), generated.player());
		give("a name", "Earth");
		played = history.takeBack().orElseThrow();

		new StandardTurn().execute(game());
		new StandardTurn().execute(other.game());

		ObjectNode expected = new ObjectMapper().createObjectNode();
		other.game().serializeTo(expected);
		ObjectNode actual = new ObjectMapper().createObjectNode();
		game().serializeTo(actual);
		assertEquals(expected, actual);
	}

	private void scrap(int ships) {
		history.record("scrapping " + ships, played, () -> game().give(new ScrapPartOfGroup(race(), game().shipGroups().findById(SHIPS).orElseThrow(), ships)));
	}

	private void give(String what, String name) {
		history.record(what, played, () -> game().give(new NamePlanet(race(), home(), name)));
	}

	private GameContext game() {
		return played.game();
	}

	private Race race() {
		return game().races().raceById("Red");
	}

	private Planet home() {
		return game().planets().ownedBy(race()).getFirst();
	}

	private ObjectNode saved() {
		ObjectNode result = new ObjectMapper().createObjectNode();
		played.serializeTo(result);
		return result;
	}
}
