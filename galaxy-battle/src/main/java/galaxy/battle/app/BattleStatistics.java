package galaxy.battle.app;

import galaxy.battle.app.TextTable.Align;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.GroupState;
import galaxy.battle.report.ShotResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The summary of a battle: outcome and totals, then one row per race.
 */
public final class BattleStatistics {
	private static final String ROW = "  %-18s %s";

	private final BattleReport report;
	private final List<String> raceOrder;
	private final Map<String, String> fleetNames;

	/**
	 * @param raceOrder  races in the order to list them
	 * @param fleetNames fleet kind of each race, shown in the races table; may be empty
	 */
	public BattleStatistics(BattleReport report, List<String> raceOrder, Map<String, String> fleetNames) {
		this.report = report;
		this.raceOrder = raceOrder;
		this.fleetNames = fleetNames;
	}

	public List<String> lines() {
		List<String> lines = new ArrayList<>();
		lines.add("Battle statistics");
		lines.add(ROW.formatted("Result", result()));
		lines.add(ROW.formatted("Rounds", number(report.rounds())));

		long fighting = sumShips(true, false);
		long watching = sumShips(false, false);
		lines.add(ROW.formatted("Ships involved", "%s (fighting %s, watching %s)".formatted(
				number(fighting + watching), number(fighting), number(watching))));
		lines.add(ROW.formatted("Ships destroyed", "%s of %s fighting".formatted(
				number(fighting - sumShips(true, true)), number(fighting))));

		lines.add(ROW.formatted("Volleys", number(report.volleys().size())));
		lines.add(ROW.formatted("Shots fired", "%s: destroyed %s, shields %s, always shields %s".formatted(
				number(report.shotsTotal()),
				number(report.shots(ShotResult.DESTROYED)),
				number(report.shots(ShotResult.SHIELDS)),
				number(report.shots(ShotResult.ALWAYS_SHIELDS)))));
		lines.add(ROW.formatted("Fighters", joined(ordered(report.fighters()))));
		lines.add(ROW.formatted("Witnesses", joined(ordered(report.witnesses()))));
		lines.add("");
		lines.add("Races");
		lines.addAll(racesTable());
		return lines;
	}

	private String result() {
		if (!report.fought()) {
			return "No battle: nobody can hurt an enemy";
		}
		if (report.stalemate()) {
			return "Stalemate: " + joined(ordered(report.survivingFighters())) + " can't hurt each other";
		}
		List<String> winners = ordered(report.winners());
		return switch (winners.size()) {
			case 0 -> "Every fighting ship was destroyed";
			case 1 -> winners.getFirst() + " wins";
			default -> joined(winners) + " win; they are not enemies";
		};
	}

	private List<String> racesTable() {
		TextTable table = new TextTable()
				.column("Race", Align.LEFT)
				.column("Fleet", Align.LEFT)
				.column("Groups", Align.RIGHT)
				.column("Ships", Align.RIGHT)
				.column("Lost", Align.RIGHT)
				.column("Left", Align.RIGHT)
				.column("Mass", Align.RIGHT)
				.column("Mass left", Align.RIGHT)
				.column("Enemies", Align.LEFT)
				.column("State", Align.LEFT);
		for (String race : raceOrder) {
			List<GroupState> groups = report.groupsOf(race);
			long before = report.shipsBefore(race);
			long left = report.shipsLeft(race);
			double mass = groups.stream().mapToDouble(group -> group.mass() * group.before()).sum();
			double massLeft = groups.stream().mapToDouble(group -> group.mass() * group.left()).sum();
			List<String> enemies = report.sides().stream()
					.filter(side -> side.race().equals(race))
					.findFirst()
					.map(side -> ordered(side.enemies()))
					.orElse(List.of());
			table.row(
					race,
					fleetNames.getOrDefault(race, "-"),
					number(groups.size()),
					number(before),
					number(before - left),
					number(left),
					decimal(mass),
					decimal(massLeft),
					enemies.isEmpty() ? "-" : String.join(", ", enemies),
					state(race, left)
			);
		}
		return table.lines();
	}

	private String state(String race, long left) {
		if (report.witnesses().contains(race)) {
			return "Out_Battle";
		}
		return left == 0 ? "Destroyed" : "In_Battle";
	}

	private long sumShips(boolean inBattle, boolean leftOnly) {
		return report.groups().stream()
				.filter(group -> group.inBattle() == inBattle)
				.mapToLong(group -> leftOnly ? group.left() : group.before())
				.sum();
	}

	private List<String> ordered(List<String> races) {
		List<String> result = new ArrayList<>(raceOrder.stream().filter(races::contains).toList());
		races.stream().filter(race -> !result.contains(race)).forEach(result::add);
		return result;
	}

	private static String joined(List<String> races) {
		return races.isEmpty() ? "none" : String.join(", ", races);
	}

	static String number(long value) {
		return String.format(Locale.ROOT, "%,d", value);
	}

	static String decimal(double value) {
		return String.format(Locale.ROOT, "%,.2f", value);
	}
}
