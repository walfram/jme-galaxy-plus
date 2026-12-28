package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.planet.PlanetId;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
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
 * @param design      name of the ship type
 * @param planet      the one it is at, empty between planets
 * @param destination name of the planet it goes to, empty if it stays
 */
public record ShipGroupSnapshot(ShipGroupId id, RaceId owner, String design, int ships,
								Optional<PlanetId> planet, Optional<String> destination) {

	public ShipGroupSnapshot(ShipGroupState state) {
		this(
				state.group(),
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
				}
		);
	}

	private ShipGroupSnapshot(ShipGroup group, Optional<Planet> planet, Optional<Planet> destination) {
		this(group.shipGroupId(), group.owner().raceId(), group.type().name(), group.groupSize(),
				planet.map(Planet::planetId), destination.map(Planet::name));
	}

	public boolean isAt(PlanetId id) {
		return planet.filter(id::equals).isPresent();
	}
}
