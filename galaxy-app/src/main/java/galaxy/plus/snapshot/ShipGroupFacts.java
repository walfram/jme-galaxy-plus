package galaxy.plus.snapshot;

import galaxy.planet.PlanetId;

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
	 * The tech levels of a group of the player, and how some of its ships can get higher ones. Empty for a group of
	 * another race.
	 */
	public Optional<Upgrades> upgrades(ShipGroupSnapshot group, int ships) {
		return yard.filter(here -> own.contains(group)).map(here -> here.upgrades(group, ships));
	}

	/**
	 * What would be left of some ships of a group. Empty if the player can't scrap them.
	 */
	public Optional<Scrapping> scrapping(ShipGroupSnapshot group, int ships) {
		return yard.filter(here -> own.contains(group) && group.hold().isOpen()).map(here -> new Scrapping(group, ships, here.available()));
	}

	/**
	 * The fleet of the group and those it could join. Empty if the player can't change that here.
	 */
	public Optional<FleetFacts> fleet(ShipGroupSnapshot group) {
		return Optional.of(group).filter(own::contains).filter(ships -> ships.hold().isOpen()).map(ships -> new FleetFacts(ships, own, fleets));
	}

	/**
	 * How some ships of a group can be given away. Empty if the player can't do that here.
	 */
	public Optional<GiftOffer> gift(ShipGroupSnapshot group, int ships) {
		return fleet(group).filter(membership -> !others.isEmpty()).map(membership -> new GiftOffer(group, ships, membership, others));
	}

	public boolean canSend(ShipGroupSnapshot group) {
		return sendable.contains(group);
	}

	public boolean canLoad(ShipGroupSnapshot group, Goods goods) {
		return carriers.contains(group) && stock.getOrDefault(goods, 0.0) > 0.0 && group.hold().takes(goods);
	}

	public boolean canUnload(ShipGroupSnapshot group) {
		return carriers.contains(group) && group.hold().cargo().quantity() > 0.0 && (takesColonists || !group.hold().hasColonists());
	}
}
