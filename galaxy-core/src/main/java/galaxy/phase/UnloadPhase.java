package galaxy.phase;

import galaxy.context.GameContext;
import galaxy.Phase;
import galaxy.state.InOrbit;

/**
 * Unloads all cargo of ship groups in orbit of a planet of their own race, if the race wants that.
 */
public final class UnloadPhase implements Phase {
	@Override
	public void execute(GameContext context) {
		context.shipGroups().orbiting().stream()
				.filter(this::unloads)
				.forEach(state -> state.planet().unload(state.group().unload()));
	}

	private boolean unloads(InOrbit state) {
		return state.group().owner().unloadsAutomatically()
				&& state.planet().owner().filter(state.group().owner()::equals).isPresent();
	}
}
