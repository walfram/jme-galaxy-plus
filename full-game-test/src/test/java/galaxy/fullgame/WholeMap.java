package galaxy.fullgame;

import galaxy.Planet;
import galaxy.context.GameContext;
import galaxy.planet.PlanetId;
import galaxy.state.ShipGroupState;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * All planets and ships of a game, whoever owns them. The planets of a generated map are numbered from 1.
 */
final class WholeMap {
	private final GameContext game;

	WholeMap(GameContext game) {
		this.game = game;
	}

	List<Planet> planets() {
		return IntStream.rangeClosed(1, game.planets().size())
				.mapToObj(number -> game.planets().findById(new PlanetId(String.valueOf(number))))
				.toList();
	}

	List<ShipGroupState> ships() {
		return Stream.of(game.shipGroups().orbiting(), game.shipGroups().launched(), game.shipGroups().inHyperspace(),
						game.shipGroups().transferring(), game.shipGroups().upgrading())
				.<ShipGroupState>flatMap(List::stream)
				.toList();
	}
}
