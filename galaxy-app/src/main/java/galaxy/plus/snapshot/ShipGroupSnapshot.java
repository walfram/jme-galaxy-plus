package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Travel;
import galaxy.context.GameContext;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.state.InHyperspace;
import galaxy.state.InOrbit;
import galaxy.state.InTransfer;
import galaxy.state.InUpgrade;
import galaxy.state.Launched;
import galaxy.state.ShipGroupState;

import java.util.Optional;

/**
 * What a player knows about a ship group at one moment. It doesn't change when the group does.
 *
 * @param canStart whether its owner can send it to a planet now
 * @param planet   the one it is at, empty between planets
 * @param journey  empty if it stays
 */
public record ShipGroupSnapshot(ShipGroupId id, RaceId owner, ShipType design, int ships, Hold hold, boolean canStart, Coordinates place,
								Optional<PlanetId> planet, Optional<Journey> journey) {

	public ShipGroupSnapshot(ShipGroupState state, GameContext game) {
		this(
				state.group(),
				game.shipGroups().departurePlanet(state.group()).isPresent() && state.group().speed() > 0.0,
				switch (state) {
					case InOrbit orbit -> orbit.planet().coordinates();
					case InUpgrade upgrade -> upgrade.planet().coordinates();
					case Launched launched -> launched.origin().coordinates();
					case InTransfer transfer -> transfer.origin().coordinates();
					case InHyperspace travelling -> travelling.coordinates();
				},
				switch (state) {
					case InOrbit orbit -> Optional.of(orbit.planet());
					case InUpgrade upgrade -> Optional.of(upgrade.planet());
					case Launched launched -> Optional.of(launched.origin());
					case InTransfer transfer -> Optional.of(transfer.origin());
					case InHyperspace travelling -> Optional.empty();
				},
				switch (state) {
					case InOrbit orbit -> Optional.empty();
					case InUpgrade upgrade -> Optional.empty();
					case Launched launched -> Optional.of(launched.destination());
					case InTransfer transfer -> Optional.of(transfer.destination());
					case InHyperspace travelling -> Optional.of(travelling.destination());
				},
				game
		);
	}

	private ShipGroupSnapshot(ShipGroup group, boolean canStart, Coordinates place, Optional<Planet> planet, Optional<Planet> destination, GameContext game) {
		this(group.shipGroupId(), group.owner().raceId(), group.type(), group.groupSize(),
				new Hold(group, game.shipGroups().planetInReach(group).isPresent()), canStart, place, planet.map(Planet::planetId),
				destination.map(goal -> new Journey(goal.name(), goal.coordinates(),
						new Travel(game.map(), game.shipGroups().travelSpeed(group)).turns(place, goal.coordinates()))));
	}

	public boolean isAt(PlanetId id) {
		return planet.filter(id::equals).isPresent();
	}

	/**
	 * One line about the group, such as "Red: 3 x Drone" or "Red: 3 x Drone (12.50 colonists) to 18, 2 turns".
	 */
	public String text() {
		String who = "%s: %d x %s%s".formatted(owner.value(), ships, design.name(), hold.text().map(" (%s)"::formatted).orElse(""));
		return journey.map(way -> who + " " + way.text()).orElse(who);
	}
}
