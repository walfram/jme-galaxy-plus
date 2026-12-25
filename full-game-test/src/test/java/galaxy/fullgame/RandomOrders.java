package galaxy.fullgame;

import galaxy.*;
import galaxy.cargo.*;
import galaxy.context.GameContext;
import galaxy.order.*;
import galaxy.production.*;
import galaxy.ship.*;
import galaxy.state.ShipGroupState;
import galaxy.upgrade.*;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Orders of all kinds for one race, made of random planets, ships and names. Many of them are impossible.
 */
final class RandomOrders {
	private static final List<String> NAMES = List.of("Alpha", "Beta", "Gamma", " Alpha ", "");

	private final GameContext game;
	private final Race race;
	private final RandomGenerator random;

	RandomOrders(GameContext game, Race race, RandomGenerator random) {
		this.game = game;
		this.race = race;
		this.random = random;
	}

	Order next() {
		return pick(random.nextInt(8) == 0 ? rareKinds() : kinds()).get();
	}

	private List<Supplier<Order>> kinds() {
		return List.of(
				() -> new NamePlanet(race, planet(), name()),
				() -> new DefineShipType(race, shipType()),
				() -> new NameShipType(race, shipType(), name()),
				() -> new DefineScience(race, science()),
				() -> new RemoveScience(race, science()),
				() -> new SplitShipGroup(race, group(), 1 + random.nextInt(4), new ShipGroupId("split" + random.nextInt(100_000))),
				() -> new JoinEqualShipGroups(race),
				this::sendShipGroup,
				() -> new UpgradeShipGroup(race, group(), upgradeTarget()),
				() -> new JoinFleet(race, group(), name()),
				() -> new JoinFleet(race, group(), name()),
				() -> new JoinFleet(race, group(), name()),
				() -> new LeaveFleet(race, group()),
				() -> new MergeFleets(race, fleet(), fleet()),
				() -> new RenameFleet(race, fleet(), name()),
				() -> new SendFleet(race, fleet(), planet()),
				() -> new UpgradeFleet(race, fleet(), upgradeTarget()),
				() -> new LoadFleet(race, fleet(), cargo()),
				() -> new UnloadFleet(race, fleet()),
				() -> new LoadShipGroup(race, group(), cargo()),
				this::unloadShipGroup,
				() -> new SetRoute(race, planet(), cargo(), planet()),
				() -> new CancelRoute(race, planet(), cargo()),
				() -> new ChangeAutoUnload(race, random.nextBoolean()),
				() -> new DiplomacyChange(race, anyRace(), pick(List.of(Diplomacy.values()))),
				() -> new VoteFor(race, anyRace())
		);
	}

	/**
	 * Orders that end what was built up, so that they mustn't come too often.
	 */
	private List<Supplier<Order>> rareKinds() {
		return List.of(
				this::startProduction,
				() -> new RemoveShipType(race, shipType()),
				() -> new ScrapShipGroup(race, group()),
				() -> new GiftShipGroup(race, group(), anyRace()),
				() -> new DisbandFleet(race, fleet()),
				() -> new ScrapFleet(race, fleet()),
				() -> new GiftFleet(race, fleet(), anyRace()),
				() -> new QuitGame(race)
		);
	}

	private Order startProduction() {
		Planet planet = planet();
		return new StartProduction(race, planet, production(random.nextInt(10) == 0 ? planet() : planet));
	}

	private Order sendShipGroup() {
		ShipGroup group = group();
		return new SendShipGroup(race, group, game.shipGroups().departurePlanet(group).orElseGet(this::planet), planet());
	}

	private Order unloadShipGroup() {
		return random.nextBoolean()
				? new UnloadShipGroup(race, group())
				: new UnloadShipGroup(race, group(), random.nextDouble() * 10.0);
	}

	/**
	 * Any planet, but half of the time one of the race's own.
	 */
	private Planet planet() {
		List<Planet> own = game.planets().ownedBy(race);
		return random.nextBoolean() && !own.isEmpty() ? pick(own) : pick(new WholeMap(game).planets());
	}

	/**
	 * Any ship group, or one that isn't in the game.
	 */
	private ShipGroup group() {
		List<ShipGroup> groups = new WholeMap(game).ships().stream()
				.map(ShipGroupState::group)
				.toList();
		List<ShipGroup> own = groups.stream().filter(group -> group.owner().equals(race)).toList();
		if (!own.isEmpty() && random.nextInt(10) > 0) {
			return pick(own);
		}
		return groups.isEmpty() || random.nextInt(5) == 0 ? new ShipGroup(race, shipType()) : pick(groups);
	}

	/**
	 * Usually one of the race's fleets, if it has any.
	 */
	private String fleet() {
		List<String> fleets = NAMES.stream().filter(name -> game.shipGroups().hasFleet(race, name)).toList();
		return fleets.isEmpty() || random.nextInt(5) == 0 ? name() : pick(fleets);
	}

	private Race anyRace() {
		return pick(game.races().playing());
	}

	private Production production(Planet planet) {
		return pick(List.<Supplier<Production>>of(
				() -> new CapitalProduction(planet),
				() -> new MaterialsProduction(planet),
				() -> new ResearchTechProduction(planet, pick(List.of(Tech.values()))),
				() -> new ResearchScienceProduction(planet, science()),
				() -> building(planet),
				() -> building(planet),
				() -> building(planet),
				() -> building(planet)
		)).get();
	}

	private Production building(Planet planet) {
		return new ShipGroupBuildProduction(planet, shipType(), game.shipGroups());
	}

	private ShipType shipType() {
		return pick(List.of(
				new ShipType(name(), new Engines(2.0), new CargoBay(1.0)),
				new ShipType(name(), new Engines(5.0), new Weapons(2, 3.0), new Shields(4.0), new CargoBay(2.0)),
				new ShipType(name(), new Engines(), new Weapons(1, 5.0), new Shields(5.0), new CargoBay())
		));
	}

	private Science science() {
		return new Science(name(), Map.of(Tech.ENGINES, 1.0, Tech.CARGO, 2.0));
	}

	private Cargo cargo() {
		double quantity = random.nextInt(4) == 0 ? 0.0 : random.nextDouble() * 5.0;
		return pick(List.of(new Colonists(quantity), new Capital(quantity), new Materials(quantity), new EmptyCargo()));
	}

	private UpgradeTarget upgradeTarget() {
		Tech tech = pick(List.of(Tech.values()));
		return pick(List.of(new HighestLevels(), new HighestLevel(tech), new ChosenLevel(tech, 1.0 + random.nextDouble())));
	}

	private String name() {
		return pick(NAMES);
	}

	private <T> T pick(List<T> choices) {
		return choices.get(random.nextInt(choices.size()));
	}
}
