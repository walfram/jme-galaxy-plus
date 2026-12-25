package galaxy.phase;

import galaxy.GalaxyConstants;
import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Cargo;
import galaxy.cargo.EmptyCargo;
import galaxy.context.GameContext;
import galaxy.context.Route;
import galaxy.context.SendingRange;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;

/**
 * Loads and launches ships by the cargo routes of the planets they orbit. Port of OpenGS's {@code LoadPhase}.
 */
public final class LoadCargo implements Phase {
	@Override
	public void execute(GameContext context) {
		for (Race race : context.races().playing()) {
			SendingRange range = new SendingRange(race, context.planets(), context.map());
			context.planets().ownedBy(race).stream()
					.flatMap(planet -> context.routes().from(planet).stream())
					.filter(route -> !route.destination().equals(route.source()))
					.filter(route -> range.covers(route.destination()))
					.forEach(route -> serve(route, race, context.shipGroups()));
		}
	}

	private void serve(Route route, Race race, ShipGroups shipGroups) {
		shipGroups.atPlanet(route.source()).stream()
				.filter(group -> group.owner().equals(race))
				.filter(group -> group.speed() > 0.0 && group.cargoCapacity() > 0.0)
				.filter(group -> isReady(group, route.cargo(), route.source()))
				.forEach(group -> shipGroups.launch(group, route.destination()));
	}

	/**
	 * Fills the group up if it can take this kind of cargo.
	 *
	 * @return whether it now carries what the route is for
	 */
	private boolean isReady(ShipGroup group, Cargo wanted, Planet planet) {
		boolean empty = group.cargo() instanceof EmptyCargo;
		if (!empty && !group.cargo().isSameKindAs(wanted)) {
			return false;
		}
		double quantity = Math.min(planet.stockOf(wanted).quantity(), group.availableCapacity());
		double needed = empty ? GalaxyConstants.CARGO_REMAINDER * group.groupSize() : 0.0;
		if (quantity > needed) {
			group.load(planet.withdraw(wanted, quantity));
		}
		return group.cargo().isSameKindAs(wanted);
	}
}
