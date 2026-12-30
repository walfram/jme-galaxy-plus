package galaxy.plus.game.command;

import galaxy.Order;
import galaxy.Planet;
import galaxy.order.GiftPartOfGroup;
import galaxy.order.JoinEqualShipGroups;
import galaxy.order.LoadPartOfGroup;
import galaxy.order.ScrapPartOfGroup;
import galaxy.order.SendFleet;
import galaxy.order.SendPartOfGroup;
import galaxy.order.SendShipGroup;
import galaxy.order.UnloadPartOfGroup;
import galaxy.order.UpgradePartOfGroup;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.Goods;
import galaxy.plus.snapshot.Mission;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.upgrade.UpgradeTarget;

import java.util.Optional;

/**
 * Turns what the player wants to do with some or all ships of a group into orders. The others of the group stay as they
 * are.
 */
public final class ShipCommands {
	private final PlayerTurn turn;
	private final PlayerShips ships;

	public ShipCommands(PlayerTurn turn) {
		this.turn = turn;
		this.ships = new PlayerShips(turn);
	}

	/**
	 * Lets ships that were to leave a planet stay there, with the whole fleet if they are in one.
	 */
	public ShipOutcome stay(ShipGroupId id) {
		Planet planet = ships.origin(ships.group(id));
		return ships.handle("letting ships stay", id, id, () -> turn.game().shipGroups().fleetOf(ships.group(id))
				.<Order>map(fleet -> new SendFleet(turn.race(), fleet, planet))
				.orElseGet(() -> new SendShipGroup(turn.race(), ships.group(id), planet, planet)));
	}

	/**
	 * Loads ships with as much of the planet's goods as there is and as fits.
	 */
	public ShipOutcome load(ShipGroupId id, int count, Goods goods) {
		ShipGroupId loaded = new ShipGroupId();
		return ships.handle("loading " + ships.label(id, count), id, loaded, () -> {
			ShipGroup group = ships.group(id);
			double space = new ShipGroup(group, count).availableCapacity();
			return new LoadPartOfGroup(turn.race(), group, count, loaded, goods.cargo(space));
		});
	}

	/**
	 * Unloads everything from ships. Colonists settle a free planet.
	 */
	public ShipOutcome unload(ShipGroupId id, int count) {
		ShipGroupId unloaded = new ShipGroupId();
		return ships.handle("unloading " + ships.label(id, count), id, unloaded, () -> new UnloadPartOfGroup(turn.race(), ships.group(id), count, unloaded));
	}

	/**
	 * Upgrades ships with the effort of the planet they are at.
	 */
	public ShipOutcome upgrade(ShipGroupId id, int count, UpgradeTarget target) {
		ShipGroupId upgraded = new ShipGroupId();
		return ships.handle("upgrading " + ships.label(id, count), id, upgraded, () -> new UpgradePartOfGroup(turn.race(), ships.group(id), count, upgraded, target));
	}

	/**
	 * Takes ships apart at the planet they are at, which gets what is left.
	 */
	public ShipOutcome scrap(ShipGroupId id, int count) {
		return ships.partWith("scrapping " + ships.label(id, count), id, () -> new ScrapPartOfGroup(turn.race(), ships.group(id), count));
	}

	/**
	 * Gives ships to another race.
	 */
	public ShipOutcome give(ShipGroupId id, int count, RaceId recipient) {
		return ships.partWith("giving %s to %s".formatted(ships.label(id, count), recipient.value()), id,
				() -> new GiftPartOfGroup(turn.race(), ships.group(id), count, new ShipGroupId(), turn.game().races().raceById(recipient)));
	}

	/**
	 * Joins all groups of the player that have the same ships at the same place.
	 *
	 * @throws IllegalStateException if the player can't give orders any more
	 */
	public void joinEqual() {
		turn.perform("joining equal groups", () -> new JoinEqualShipGroups(turn.race()));
	}

	/**
	 * Where ships could go.
	 */
	public Mission mission(ShipGroupId id, int count) {
		ShipGroup group = ships.group(id);
		return new Mission(turn.game(), group, count, ships.origin(group));
	}

	/**
	 * Sends ships to a planet when the turn ends.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> send(ShipGroupId id, int count, PlanetId destination) {
		return turn.give("sending " + ships.label(id, count), () -> new SendPartOfGroup(turn.race(), ships.group(id), count, new ShipGroupId(),
				ships.origin(ships.group(id)), turn.game().planets().findById(destination)));
	}
}
