package galaxy.battle;

import galaxy.Race;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.BattleSide;
import galaxy.battle.report.GroupState;
import galaxy.battle.report.Shot;
import galaxy.battle.report.ShotResult;
import galaxy.battle.report.Volley;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.Materials;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * Fights one battle between the given fleets and reports what happened. Port of OpenGS's
 * {@code objects.battle.StandartBattleGenerator}, without its filters (capture, splinters, containers).
 * <p>
 * The battle runs in rounds. At the start of each round every surviving armed ship is reloaded;
 * ships then fire in random order, all races mixed, until each has fired once. A ship fires all its
 * guns, each at a random enemy ship. A ship that can no longer hurt any enemy stops firing for good.
 * The battle ends when a round starts with no ship left to fire.
 * <p>
 * The same fleets and seed always give the same battle. Random numbers come from
 * {@link java.util.Random}, as in OpenGS.
 */
public final class BattleGenerator {
	private static final Logger logger = getLogger(BattleGenerator.class);
	private static final Comparator<Race> BY_ID = Comparator.comparing(race -> race.raceId().value());

	private final Map<Race, Collection<ShipGroup>> fleets;
	private final long seed;

	public BattleGenerator(Map<Race, Collection<ShipGroup>> fleets, long seed) {
		this.fleets = fleets;
		this.seed = seed;
	}

	/**
	 * Fights the battle. The fleets themselves are not changed; use {@link Survivors} to get what is left.
	 *
	 * @return the report; it has 0 rounds when no battle took place, because nobody could hurt anybody
	 */
	public BattleReport generate() {
		Random random = new Random(seed);
		Map<Race, BattleRace> races = new TreeMap<>(BY_ID);
		List<BattleGroup> allGroups = new ArrayList<>();

		fleets.keySet().stream().sorted(BY_ID).forEach(race -> {
			BattleRace battleRace = races.computeIfAbsent(race, BattleRace::new);
			for (ShipGroup group : fleets.get(race)) {
				if (group.groupSize() <= 0) {
					continue;
				}
				if (!group.owner().equals(race)) {
					throw new IllegalArgumentException("Group %s is listed for %s but owned by %s".formatted(
							group.shipGroupId().value(), race.raceId().value(), group.owner().raceId().value()));
				}
				BattleGroup battleGroup = new BattleGroup(allGroups.size(), group);
				allGroups.add(battleGroup);
				battleRace.addGroup(battleGroup);
			}
		});

		List<BattleRace> involved = prepare(races.values());
		if (involved.isEmpty()) {
			logger.info("Battle not fought: {} races present, nobody can hurt an enemy", races.size());
			races.values().forEach(BattleRace::leaveBattle);
			return report(races.values(), allGroups, 0, List.of());
		}

		logger.info("Battle: {} races present, {} fighting, {} groups", races.size(), involved.size(), allGroups.size());

		List<Volley> volleys = new ArrayList<>();
		int rounds = fight(involved, random, volleys);

		logger.info("Battle finished after {} rounds, {} volleys", rounds, volleys.size());
		return report(races.values(), allGroups, rounds, volleys);
	}

	/**
	 * Port of {@code StandartBattleGenerator.prepareBattle}: decides who fights, and whether anyone
	 * can hurt anyone at all.
	 *
	 * @return the races in the battle; empty when there is no battle
	 */
	private static List<BattleRace> prepare(Collection<BattleRace> races) {
		long racesWithShips = races.stream().filter(BattleRace::hasGroups).count();
		if (racesWithShips <= 1) {
			return List.of();
		}

		for (BattleRace race : races) {
			race.leaveBattle();
		}
		for (BattleRace race : races) {
			race.initEnemies(races);
		}
		List<BattleRace> involved = races.stream().filter(BattleRace::inBattle).toList();
		if (involved.isEmpty()) {
			return List.of();
		}

		for (BattleRace race : involved) {
			race.initGroupsState();
		}

		for (BattleRace hunter : involved) {
			double reach = hunter.maxOffence() + 1.0;
			for (BattleRace target : hunter.enemies()) {
				BattleGroup weakest = target.minDefenceGroup();
				if (weakest != null && weakest.defence() < reach) {
					return involved;
				}
			}
		}
		return List.of();
	}

	/**
	 * Port of the round loop in {@code StandartBattleGenerator.generate}.
	 *
	 * @return the number of rounds in which a ship fired
	 */
	private static int fight(List<BattleRace> involved, Random random, List<Volley> volleys) {
		List<BattleRace> hunters = new ArrayList<>();
		for (BattleRace race : involved) {
			if (!race.enemies().isEmpty()) {
				hunters.add(race);
			}
		}

		int round = 0;
		int lastRoundFired = 0;
		while (true) {
			int attackersLeft = 0;
			for (BattleRace race : hunters) {
				race.recharge();
				attackersLeft += race.attackersCount();
			}
			if (attackersLeft == 0) {
				break;
			}
			round++;
			logger.debug("Round {}: {} ships to fire", round, attackersLeft);

			while (attackersLeft > 0) {
				// pick one of the ships that haven't fired yet this round, all races mixed
				int attackerNumber = random.nextInt(attackersLeft);
				int attackingRaceNumber = 0;
				BattleRace attackingRace;
				while (true) {
					BattleRace race = hunters.get(attackingRaceNumber);
					int size = race.attackersCount();
					if (attackerNumber < size) {
						attackingRace = race;
						break;
					}
					attackerNumber -= size;
					attackingRaceNumber++;
				}

				List<BattleRace> enemies = attackingRace.enemies();
				int targetsLeft = 0;
				for (BattleRace enemy : enemies) {
					targetsLeft += enemy.shipsCount();
				}
				if (targetsLeft == 0) {
					attackersLeft -= attackingRace.attackersCount();
					hunters.remove(attackingRaceNumber);
					continue;
				}

				BattleGroup attacker = attackingRace.selectAttacker(attackerNumber);
				attackersLeft--;

				BattleGroup weakestTarget = seekTarget(enemies, attacker.offence());
				int attacks = attacker.guns();
				List<Shot> shots = new ArrayList<>();
				while (true) {
					if (targetsLeft == 0) {
						attackersLeft -= attackingRace.attackersCount();
						hunters.remove(attackingRace);
						break;
					}
					if (weakestTarget == null) {
						logger.trace("{} can no longer hurt any enemy", attacker);
						attackingRace.removeAttacker();
						if (!attackingRace.hasAttackers()) {
							hunters.remove(attackingRace);
						}
						break;
					}
					if (attacks-- <= 0) {
						break;
					}

					// pick a random enemy ship, all enemy races mixed
					int targetNumber = random.nextInt(targetsLeft);
					BattleRace targetRace;
					int targetRaceNumber = 0;
					while (true) {
						targetRace = enemies.get(targetRaceNumber);
						int size = targetRace.shipsCount();
						if (targetNumber < size) {
							break;
						}
						targetNumber -= size;
						targetRaceNumber++;
					}
					BattleGroup target = targetRace.targetShip(targetNumber);

					ShotResult result = attacker.fire(target, random);
					shots.add(new Shot(target.index(), result));
					logger.trace("{} fires on {}: {}", attacker, target, result);
					if (result != ShotResult.DESTROYED) {
						continue;
					}

					if (targetRace.removeShip(target, targetNumber)) {
						attackersLeft--;
					}
					targetsLeft--;

					if (target == weakestTarget && target.left == 0) {
						weakestTarget = seekTarget(enemies, attacker.offence());
					}
					if (!targetRace.hasAttackers()) {
						hunters.remove(targetRace);
					}
				}

				if (!shots.isEmpty()) {
					volleys.add(new Volley(round, attacker.index(), shots));
					lastRoundFired = round;
				}
			}
		}
		return lastRoundFired;
	}

	/**
	 * The weakest enemy group the attacker can still hurt, or {@code null} if there is none.
	 * Enemies are checked biggest fleet first, as in OpenGS.
	 */
	private static BattleGroup seekTarget(List<BattleRace> enemies, double offence) {
		double reach = offence + 1.0;
		for (BattleRace target : enemies) {
			BattleGroup weakest = target.minDefenceGroup();
			if (weakest != null && weakest.defence() < reach) {
				return weakest;
			}
		}
		return null;
	}

	private BattleReport report(Collection<BattleRace> races, List<BattleGroup> groups, int rounds, List<Volley> volleys) {
		List<BattleSide> sides = new ArrayList<>();
		List<GroupState> states = new ArrayList<>(groups.size());
		for (BattleRace race : races) {
			sides.add(new BattleSide(
					race.race().raceId().value(),
					race.inBattle(),
					race.enemies().stream().map(enemy -> enemy.race().raceId().value()).toList()
			));
			for (BattleGroup group : race.groups()) {
				states.add(state(group, race.inBattle()));
			}
		}
		states.sort(Comparator.comparingInt(GroupState::index));
		return new BattleReport(seed, rounds, sides, states, volleys);
	}

	private static GroupState state(BattleGroup battleGroup, boolean inBattle) {
		ShipGroup group = battleGroup.group();
		ShipType type = group.type();
		TechLevels tech = group.techLevels();
		Cargo cargo = group.cargo();
		int before = group.groupSize();
		return new GroupState(
				battleGroup.index(),
				group.shipGroupId().value(),
				group.owner().raceId().value(),
				new GroupState.ShipDesign(
						type.name(),
						type.engines().size(),
						type.weapons().guns(),
						type.weapons().caliber(),
						type.shields().size(),
						type.cargoBay().size()
				),
				new GroupState.GroupTech(
						tech.engines().value(),
						tech.weapons().value(),
						tech.shields().value(),
						tech.cargo().value()
				),
				cargoKind(cargo),
				cargo.quantity(),
				group.mass(),
				battleGroup.offence(),
				battleGroup.defence(),
				before,
				inBattle ? battleGroup.left() : before,
				inBattle
		);
	}

	private static String cargoKind(Cargo cargo) {
		if (cargo.quantity() <= 0.0) {
			return "-";
		}
		return switch (cargo) {
			case Colonists ignored -> "COL";
			case Capital ignored -> "CAP";
			case Materials ignored -> "MAT";
			default -> "-";
		};
	}
}
