package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.battle.report.BattleReport;
import galaxy.bombing.Bombing;
import galaxy.context.GameContext;
import galaxy.context.PlanetBattle;
import galaxy.news.PlanetSettled;
import galaxy.news.RaceLeft;
import galaxy.news.ShipsArrived;
import galaxy.news.TurnEvent;
import galaxy.plus.snapshot.ReportLine.Importance;
import galaxy.race.RaceId;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Puts into words what happened in the turn that has just been played. Something concerns the player if their race took
 * part or was there, as in OpenGS, or if it happened at one of their planets. If their race has left the game, they
 * watch the others, and everything concerns them.
 */
public record LastTurn(GameContext game, RaceId player) {

	/**
	 * First the attacks, and then the rest.
	 */
	public TurnReport report() {
		return new TurnReport(game.turn().number(), Stream.of(battles(), bombings(), others()).flatMap(lines -> lines).toList());
	}

	/**
	 * A line for each race that fought.
	 */
	private Stream<ReportLine> battles() {
		return game.battles().all().stream().flatMap(battle -> battle.report().fighters().stream()
				.map(race -> new ReportLine(battle.planet(), losses(battle.report(), race), attack(concernsPlayer(battle)))));
	}

	private boolean concernsPlayer(PlanetBattle battle) {
		return isOwn(battle.planet()) || battle.report().sides().stream().anyMatch(side -> side.race().equals(player.value()));
	}

	private String losses(BattleReport report, String race) {
		long before = report.shipsBefore(race);
		return "Battle: %s lost %d of %d %s".formatted(race, before - report.shipsLeft(race), before, before == 1 ? "ship" : "ships");
	}

	private Stream<ReportLine> bombings() {
		return game.bombings().all().stream().map(bombing -> new ReportLine(bombing.planet(), damage(bombing),
				attack(isPlayer(bombing.owner()) || isPlayer(bombing.bomber()))));
	}

	private String damage(Bombing bombing) {
		String who = "%s bombed %s: ".formatted(bombing.bomber().raceId().value(), bombing.owner().raceId().value());
		return who + switch (bombing.result()) {
			case WIPED -> "nobody is left";
			case DAMAGED -> "%s people and %s industry lost".formatted(
					new Amount(bombing.before().population() - bombing.after().population()).text(),
					new Amount(bombing.before().industry() - bombing.after().industry()).text());
		};
	}

	/**
	 * Equal ships that arrive at the same planet are one line, although they may be several groups.
	 */
	private Stream<ReportLine> others() {
		Map<TurnEvent, Integer> ships = new LinkedHashMap<>();
		for (TurnEvent event : game.news().latest()) {
			switch (event) {
				case ShipsArrived arrival -> ships.merge(new ShipsArrived(arrival.owner(), arrival.design(), 1, arrival.planet()), arrival.ships(), Integer::sum);
				case PlanetSettled settled -> ships.put(settled, 0);
				case RaceLeft left -> ships.put(left, 0);
			}
		}
		return ships.entrySet().stream().map(entry -> line(entry.getKey(), entry.getValue()));
	}

	private ReportLine line(TurnEvent event, int ships) {
		return switch (event) {
			case ShipsArrived arrival -> new ReportLine(arrival.planet(),
					"%s: %d x %s arrived".formatted(arrival.owner().raceId().value(), ships, arrival.design().name()),
					news(isPlayer(arrival.owner()) || isOwn(arrival.planet())));
			case PlanetSettled settled -> new ReportLine(settled.planet(),
					"%s has settled this planet".formatted(settled.race().raceId().value()), news(isPlayer(settled.race())));
			case RaceLeft left -> new ReportLine("%s has left the game".formatted(left.race().raceId().value()));
		};
	}

	private Importance attack(boolean concernsPlayer) {
		return concernsPlayer ? Importance.URGENT : news(false);
	}

	private Importance news(boolean concernsPlayer) {
		return concernsPlayer || isWatching() ? Importance.OWN : Importance.OTHERS;
	}

	private boolean isWatching() {
		return game.races().playing().stream().noneMatch(this::isPlayer);
	}

	private boolean isPlayer(Race race) {
		return race.raceId().equals(player);
	}

	private boolean isOwn(Planet planet) {
		return planet.owner().filter(this::isPlayer).isPresent()
				// it was, until this turn
				|| game.bombings().at(planet).stream().map(Bombing::owner).anyMatch(this::isPlayer);
	}
}
