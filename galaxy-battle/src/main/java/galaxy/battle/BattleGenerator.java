package galaxy.battle;

import galaxy.Race;
import galaxy.ship.ShipGroup;
import jme3utilities.math.noise.Generator;
import org.slf4j.Logger;

import java.util.*;
import java.util.stream.Collectors;

import static org.slf4j.LoggerFactory.getLogger;

public final class BattleGenerator {

	private static final Logger logger = getLogger(BattleGenerator.class);

	private final Map<Race, Collection<ShipGroup>> fleets;
	private final Generator generator;

	public BattleGenerator(Map<Race, Collection<ShipGroup>> fleets) {
		this.fleets = fleets;
		this.generator = new Generator(1337);
	}

	public Map<Race, Collection<ShipGroup>> generate() {
		logger.info("Generating battle");

		Map<Race, Collection<BattleGroup>> battleGroups = new HashMap<>(fleets.size());

		for (Map.Entry<Race, Collection<ShipGroup>> entry : fleets.entrySet()) {
			Race race = entry.getKey();
			Collection<ShipGroup> ships = entry.getValue();
			battleGroups.put(race, new ArrayList<>(new BattleGroupsOf(ships).value()));
		}

		logger.info("battle groups size = {}", battleGroups.size());

		List<BattleGroup> attackers = new Attackers(battleGroups).asList();
		if (attackers.isEmpty()) {
			logger.info("No armed ship groups found, no battle commenced");
			return Map.copyOf(fleets);
		}

		// TODO check races >= 2 ???

		Optional<BattleGroup> checkAttacker = new MaxOffence(battleGroups).shipGroup();
		if (checkAttacker.isEmpty()) {
			logger.info("No check attacker found, no battle commenced");
			return Map.copyOf(fleets);
		}

		Optional<BattleGroup> checkDefender = new MinDefence(battleGroups).shipGroup();
		if (checkDefender.isEmpty()) {
			logger.info("No check defender found, no battle commenced");
			return Map.copyOf(fleets);
		}

		while (true) {
			List<BattleGroup> active = attackersWithTargets(battleGroups);
			if (active.isEmpty()) {
				logger.info("No ship can hurt an enemy, battle finished");
				break;
			}

			BattleGroup attacker = new RandomAttacker(active, generator).pick();
			logger.debug("Attacker: {}", attacker);

			List<BattleGroup> targets = new ArrayList<>(new Targets(battleGroups, attacker).pick());

			for (int shot = 0; shot < attacker.guns() && !targets.isEmpty(); shot++) {
				int index = generator.nextInt(targets.size());
				BattleGroup target = targets.get(index);

				if (attacker.attack(target, generator)) {
					logger.debug("DESTROY: {} attacked {}", attacker, target);
					targets.remove(index);
					battleGroups.computeIfPresent(target.owner(), (owner, group) -> {
						group.remove(target);
						return group.isEmpty() ? null : group;
					});
				} else {
					logger.debug("MISS: {} attacked {}", attacker, target);
				}
			}
		}

		Map<Race, Collection<ShipGroup>> survivors = new HashMap<>(battleGroups.size());
		for (Race race : battleGroups.keySet()) {
			Collection<BattleGroup> groups = battleGroups.get(race);

			if (groups == null) {
				logger.warn("groups for race {} is null", race);
				continue;
			}

			if (groups.isEmpty()) {
				continue;
			}

			groups.stream()
					.collect(Collectors.groupingBy(BattleGroup::shipGroupId))
					.forEach((id, list) -> {
						ShipGroup shipGroup = list.getFirst().asShipGroup(list.size());
						survivors.computeIfAbsent(race, k -> new ArrayList<>()).add(shipGroup);
					});
		}

		return Map.copyOf(survivors);
	}

	/**
	 * Surviving armed ships that can still destroy at least one enemy ship. Empty when the battle is won or stalemated.
	 */
	private static List<BattleGroup> attackersWithTargets(Map<Race, Collection<BattleGroup>> battleGroups) {
		Map<Race, Double> minDefences = new HashMap<>();
		battleGroups.forEach((race, groups) -> minDefences.put(
				race,
				groups.stream().mapToDouble(BattleGroup::defenceValue).min().orElse(Double.POSITIVE_INFINITY)
		));

		return new Attackers(battleGroups).asList().stream()
				.filter(attacker -> minDefences.entrySet().stream()
						.filter(e -> !e.getKey().equals(attacker.owner()))
						.anyMatch(e -> attacker.attackValue() + 1.0 > e.getValue()))
				.toList();
	}
}
