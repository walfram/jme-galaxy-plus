package galaxy.plus.snapshot.ships;

import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Goods;
import galaxy.plus.snapshot.PlanetDetails;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.snapshot.RaceSnapshot;
import galaxy.plus.snapshot.ShipGroupSnapshot;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The ship groups at a planet, and what the player can do with them.
 *
 * @param own            those of the groups that take orders from the player
 * @param yard           empty if the player can't give orders at all
 * @param sendable       those of the groups that the player can send away
 * @param carriers       those of the groups that the player can load or unload, if there is something to load or unload
 * @param fleets         names of all fleets of the player, wherever they are
 * @param others         the other races in the game
 * @param stock          what the player can take from the planet, empty if it isn't theirs
 * @param takesColonists whether the player's colonists can live here
 */
public record ShipGroupFacts(List<ShipGroupSnapshot> groups, List<ShipGroupSnapshot> own, Optional<Shipyard> yard, List<ShipGroupSnapshot> sendable, List<ShipGroupSnapshot> carriers,
							 List<String> fleets, List<RaceSnapshot> others, Map<Goods, Double> stock, boolean takesColonists) {

	public ShipGroupFacts {
		groups = List.copyOf(groups);
		own = List.copyOf(own);
		sendable = List.copyOf(sendable);
		carriers = List.copyOf(carriers);
		fleets = List.copyOf(fleets);
		others = List.copyOf(others);
		stock = Map.copyOf(stock);
	}

	/**
	 * No ships at all.
	 */
	public ShipGroupFacts() {
		this(List.of(), List.of(), Optional.empty(), List.of(), List.of(), List.of(), List.of(), Map.of(), false);
	}

	public ShipGroupFacts(GalaxySnapshot galaxy, PlanetId planet) {
		this(galaxy, galaxy.planet(planet), galaxy.shipsAt(planet), galaxy.shipsAt(planet).stream()
				.filter(group -> galaxy.takesOrders() && group.owner().equals(galaxy.player()))
				.toList());
	}

	private ShipGroupFacts(GalaxySnapshot galaxy, PlanetSnapshot planet, List<ShipGroupSnapshot> groups, List<ShipGroupSnapshot> own) {
		this(
				groups,
				own,
				galaxy.techLevels().map(levels -> new Shipyard(levels, planet.belongsTo(galaxy.player()), planet.details().map(PlanetDetails::effort).orElse(0.0))),
				own.stream().filter(ShipGroupSnapshot::canStart).toList(),
				own.stream().filter(group -> group.hold().isOpen() && group.hold().capacity() > 0.0).toList(),
				galaxy.fleets(),
				galaxy.standings().stream().filter(race -> !race.id().equals(galaxy.player())).toList(),
				planet.details().filter(details -> planet.belongsTo(galaxy.player())).map(PlanetDetails::stock).orElse(Map.of()),
				planet.isIdentified() && planet.owner().isEmpty() || planet.belongsTo(galaxy.player())
		);
	}

	/**
	 * The tech levels of some ships of the player, and how they can get higher ones. Empty for those of another race.
	 */
	public Optional<Upgrades> upgrades(ShipSelection ships) {
		return yard.filter(here -> own.containsAll(ships.groups())).map(here -> here.upgrades(ships));
	}

	/**
	 * What would be left of some ships. Empty if the player can't scrap them.
	 */
	public Optional<Scrapping> scrapping(ShipSelection ships) {
		return yard.filter(here -> isInReach(ships)).map(here -> new Scrapping(ships, here.available()));
	}

	/**
	 * The fleet of the group and those it could join. Empty if the player can't change that here.
	 */
	public Optional<FleetFacts> fleet(ShipGroupSnapshot group) {
		return Optional.of(group).filter(own::contains).filter(ships -> ships.hold().isOpen()).map(ships -> new FleetFacts(ships, own, fleets));
	}

	/**
	 * All ships of the fleet the group is in. Empty if it is in none, or if the player can't do anything with it here.
	 */
	public Optional<ShipSelection> wholeFleet(ShipGroupSnapshot group) {
		return fleet(group).flatMap(FleetFacts::name)
				.map(name -> new ShipSelection(name, own.stream().filter(member -> member.fleet().equals(group.fleet())).toList()));
	}

	/**
	 * How some ships can be given away. Empty if the player can't do that here.
	 */
	public Optional<GiftOffer> gift(ShipSelection ships) {
		return isInReach(ships) && !others.isEmpty() ? Optional.of(new GiftOffer(ships, others)) : Optional.empty();
	}

	public boolean canSend(ShipSelection ships) {
		return sendable.containsAll(ships.groups());
	}

	/**
	 * Whether there is something to load and room for it in some of the ships. The others of a fleet stay as they are.
	 */
	public boolean canLoad(ShipSelection ships, Goods goods) {
		return stock.getOrDefault(goods, 0.0) > 0.0 && ships.groups().stream().anyMatch(group -> carriers.contains(group) && group.hold().takes(goods));
	}

	/**
	 * Whether there is something to unload. If one group of a fleet can't leave its cargo here, none does.
	 */
	public boolean canUnload(ShipSelection ships) {
		return isInReach(ships)
				&& ships.groups().stream().anyMatch(group -> group.hold().cargo().quantity() > 0.0)
				&& (takesColonists || ships.groups().stream().noneMatch(group -> group.hold().hasColonists()));
	}

	private boolean isInReach(ShipSelection ships) {
		return own.containsAll(ships.groups()) && ships.groups().stream().allMatch(group -> group.hold().isOpen());
	}
}
