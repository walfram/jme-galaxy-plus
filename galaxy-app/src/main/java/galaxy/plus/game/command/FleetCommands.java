package galaxy.plus.game.command;

import galaxy.order.DisbandFleet;
import galaxy.order.GiftFleet;
import galaxy.order.JoinFleetWithPartOfGroup;
import galaxy.order.LeaveFleet;
import galaxy.order.LoadFleet;
import galaxy.order.MergeFleets;
import galaxy.order.RenameFleet;
import galaxy.order.ScrapFleet;
import galaxy.order.SendFleet;
import galaxy.order.SplitShipGroup;
import galaxy.order.UnloadFleet;
import galaxy.order.UpgradeFleet;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.Goods;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.draft.TypedName;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.upgrade.UpgradeTarget;

import java.util.Optional;

/**
 * Turns what the player wants to do with fleets into orders. A fleet is found by any of its groups, the member.
 */
public final class FleetCommands {
	private final PlayerTurn turn;
	private final PlayerShips ships;

	public FleetCommands(PlayerTurn turn) {
		this.turn = turn;
		this.ships = new PlayerShips(turn);
	}

	/**
	 * Puts ships of a group into a new fleet. The others of the group stay as they are.
	 */
	public ShipOutcome start(ShipGroupId id, int count, String name) {
		TypedName typed = new TypedName(name);
		return typed.problem()
				.or(() -> turn.game().shipGroups().hasFleet(turn.race(), typed.value()) ? Optional.of("There already is a fleet " + typed.value()) : Optional.empty())
				.<ShipOutcome>map(ShipOutcome.Refused::new)
				.orElseGet(() -> join(id, count, typed.value()));
	}

	/**
	 * Puts ships of a group into a fleet at the same place. The others of the group stay as they are.
	 */
	public ShipOutcome join(ShipGroupId id, int count, String fleet) {
		ShipGroupId joined = new ShipGroupId();
		return ships.handle("%s joining %s".formatted(ships.label(id, count), fleet), id, joined,
				() -> new JoinFleetWithPartOfGroup(turn.race(), ships.group(id), count, joined, fleet));
	}

	/**
	 * Takes ships of a group out of their fleet. The others of the group stay in it.
	 */
	public ShipOutcome leave(ShipGroupId id, int count) {
		ShipGroupId separated = new ShipGroupId();
		// ships that are split off are in no fleet
		return ships.handle("taking out " + ships.label(id, count), id, separated, () -> count == ships.group(id).groupSize()
				? new LeaveFleet(turn.race(), ships.group(id))
				: new SplitShipGroup(turn.race(), ships.group(id), count, separated));
	}

	/**
	 * Gives a fleet another name.
	 */
	public ShipOutcome rename(ShipGroupId member, String name) {
		TypedName typed = new TypedName(name);
		return typed.problem()
				.<ShipOutcome>map(ShipOutcome.Refused::new)
				.orElseGet(() -> ships.handle("renaming " + fleetOf(member), member, member, () -> new RenameFleet(turn.race(), fleetOf(member), typed.value())));
	}

	/**
	 * Ends a fleet. Its groups stay where they are.
	 */
	public ShipOutcome breakUp(ShipGroupId member) {
		return ships.handle("breaking up " + fleetOf(member), member, member, () -> new DisbandFleet(turn.race(), fleetOf(member)));
	}

	/**
	 * Moves all groups of a fleet to another one at the same place.
	 */
	public ShipOutcome merge(ShipGroupId member, String into) {
		return ships.handle("%s joining %s".formatted(fleetOf(member), into), member, member, () -> new MergeFleets(turn.race(), fleetOf(member), into));
	}

	/**
	 * Loads a fleet with as much of the planet's goods as there is and as fits. Groups with other cargo stay as they are.
	 */
	public ShipOutcome load(ShipGroupId member, Goods goods) {
		return ships.handle("loading " + fleetOf(member), member, member, () -> new LoadFleet(turn.race(), fleetOf(member), goods.cargo(1.0)));
	}

	/**
	 * Unloads everything from a fleet. Colonists settle a free planet.
	 */
	public ShipOutcome unload(ShipGroupId member) {
		return ships.handle("unloading " + fleetOf(member), member, member, () -> new UnloadFleet(turn.race(), fleetOf(member)));
	}

	/**
	 * Upgrades a whole fleet with the effort of the planet it is at.
	 */
	public ShipOutcome upgrade(ShipGroupId member, UpgradeTarget target) {
		return ships.handle("upgrading " + fleetOf(member), member, member, () -> new UpgradeFleet(turn.race(), fleetOf(member), target));
	}

	/**
	 * Takes all ships of a fleet apart at the planet they are at, which gets what is left.
	 */
	public ShipOutcome scrap(ShipGroupId member) {
		return ships.partWith("scrapping " + fleetOf(member), member, () -> new ScrapFleet(turn.race(), fleetOf(member)));
	}

	/**
	 * Gives a whole fleet to another race.
	 */
	public ShipOutcome give(ShipGroupId member, RaceId recipient) {
		String fleet = fleetOf(member);
		return ships.partWith("giving %s to %s".formatted(fleet, recipient.value()), member,
				() -> new GiftFleet(turn.race(), fleet, turn.game().races().raceById(recipient)));
	}

	/**
	 * Where a whole fleet could go.
	 */
	public Mission mission(ShipGroupId member) {
		ShipGroup group = ships.group(member);
		return new Mission(turn.game(), fleetOf(member), group, ships.origin(group));
	}

	/**
	 * Sends a whole fleet to a planet when the turn ends.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> send(ShipGroupId member, PlanetId destination) {
		String fleet = fleetOf(member);
		return turn.give("sending " + fleet, () -> new SendFleet(turn.race(), fleet, turn.game().planets().findById(destination)));
	}

	private String fleetOf(ShipGroupId member) {
		return turn.game().shipGroups().fleetOf(ships.group(member)).orElseThrow(() -> new IllegalStateException("These ships are in no fleet"));
	}
}
