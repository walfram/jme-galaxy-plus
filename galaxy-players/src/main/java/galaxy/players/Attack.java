package galaxy.players;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.JoinFleet;
import galaxy.order.SendFleet;
import galaxy.order.SendShipGroup;
import galaxy.state.InOrbit;

import java.util.List;

/**
 * Gathers warships at one planet and sends them to the nearest enemy planet it knows of, as a fleet. If it
 * knows of none, they go to the nearest planet it can't see. A fleet goes on to the next
 * planet when the enemy is gone.
 */
final class Attack implements Habit {
	private final Designs designs = new Designs();
	private final int waveSize;

	Attack(int waveSize) {
		this.waveSize = waveSize;
	}

	@Override
	public void act(GameContext game, Race race) {
		Surroundings surroundings = new Surroundings(game, race);
		surroundings.own().findFirst().ifPresent(base -> {
			List<InOrbit> warships = surroundings.orbiting(designs.warship());
			for (InOrbit state : warships) {
				if (game.shipGroups().fleetOf(state.group()).isEmpty() && !state.planet().equals(base)) {
					game.give(new SendShipGroup(race, state.group(), state.planet(), base));
				}
			}
			startWave(game, race, base);
			warships.stream()
					.filter(state -> !isHostile(state.planet(), race))
					.flatMap(state -> game.shipGroups().fleetOf(state.group()).stream()
							.map(fleet -> new Wave(fleet, state.planet())))
					.distinct()
					.forEach(wave -> surroundings.nearest(wave.planet(), surroundings.hostile()).findFirst()
							// probably somebody lives where no scout survives
							.or(() -> surroundings.nearest(wave.planet(), surroundings.unidentified()).findFirst())
							.ifPresent(enemy -> game.give(new SendFleet(race, wave.fleet(), enemy))));
		});
	}

	private void startWave(GameContext game, Race race, Planet base) {
		List<InOrbit> waiting = new Surroundings(game, race).orbiting(designs.warship()).stream()
				.filter(state -> state.planet().equals(base) && game.shipGroups().fleetOf(state.group()).isEmpty())
				.toList();
		if (waiting.stream().mapToInt(state -> state.group().groupSize()).sum() >= waveSize) {
			waiting.forEach(state -> game.give(new JoinFleet(race, state.group(), "Wave" + game.turn().number())));
		}
	}

	private boolean isHostile(Planet planet, Race race) {
		return planet.owner().filter(race::atWarWith).isPresent();
	}

	private record Wave(String fleet, Planet planet) {
	}
}
