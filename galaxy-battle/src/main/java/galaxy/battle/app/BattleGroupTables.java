package galaxy.battle.app;

import galaxy.battle.app.TextTable.Align;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.GroupState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One table per race of its groups before and after the battle, laid out as in OpenGS's battle
 * report ({@code BattlesParameterWithoutProtocol.writeResult}):
 * <pre>
 * #  ships before        D  drive tech       T  cargo type
 * T  ship type           W  weapons tech     Q  cargo quantity
 *                        S  shields tech     L  ships left
 *                        C  cargo tech
 * </pre>
 * followed by {@code In_Battle} or {@code Out_Battle}.
 */
public final class BattleGroupTables {
	private final BattleReport report;
	private final List<String> raceOrder;

	public BattleGroupTables(BattleReport report, List<String> raceOrder) {
		this.report = report;
		this.raceOrder = raceOrder;
	}

	public List<String> lines() {
		List<String> lines = new ArrayList<>();
		for (String race : raceOrder) {
			List<GroupState> groups = report.groupsOf(race);
			if (groups.isEmpty()) {
				continue;
			}
			if (!lines.isEmpty()) {
				lines.add("");
			}
			lines.add(race + " Groups");
			lines.add("");
			TextTable table = new TextTable()
					.column("#", Align.RIGHT)
					.column("T", Align.LEFT)
					.column("D", Align.RIGHT)
					.column("W", Align.RIGHT)
					.column("S", Align.RIGHT)
					.column("C", Align.RIGHT)
					.column("T", Align.LEFT)
					.column("Q", Align.RIGHT)
					.column("L", Align.RIGHT)
					.column("", Align.LEFT);
			for (GroupState group : groups) {
				table.row(
						group.before(),
						group.design().name(),
						tech(group.tech().engines()),
						tech(group.tech().weapons()),
						tech(group.tech().shields()),
						tech(group.tech().cargo()),
						group.cargo(),
						tech(group.cargoAmount()),
						group.left(),
						group.inBattle() ? "In_Battle" : "Out_Battle"
				);
			}
			lines.addAll(table.lines());
		}
		return lines;
	}

	private static String tech(double value) {
		return String.format(Locale.ROOT, "%.2f", value);
	}
}
