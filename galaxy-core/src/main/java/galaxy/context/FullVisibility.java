package galaxy.context;

import galaxy.Planet;
import galaxy.planet.Coordinates;
import galaxy.state.ShipGroupState;

import java.util.List;

/**
 * For somebody from whom nothing has to be hidden, because they don't play, or no longer.
 */
public final class FullVisibility implements Visibility {
	private final GameContext game;

	public FullVisibility(GameContext game) {
		this.game = game;
	}

	@Override
	public boolean identifies(Planet planet) {
		return true;
	}

	@Override
	public List<ShipGroupState> ships() {
		return game.shipGroups().all();
	}

	/**
	 * None, because all ships are known.
	 */
	@Override
	public List<Approach> approaches() {
		return List.of();
	}

	/**
	 * None, because all ships are known.
	 */
	@Override
	public List<Coordinates> unidentified() {
		return List.of();
	}
}
