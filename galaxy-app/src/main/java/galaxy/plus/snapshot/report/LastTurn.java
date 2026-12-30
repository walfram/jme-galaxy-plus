package galaxy.plus.snapshot.report;

import galaxy.Planet;
import galaxy.Race;
import galaxy.battle.report.BattleReport;
import galaxy.bombing.Bombing;
import galaxy.context.GameContext;
import galaxy.context.PlanetBattle;
import galaxy.context.Visibility;
import galaxy.news.PlanetSettled;
import galaxy.news.RaceLeft;
import galaxy.news.ShipsArrived;
import galaxy.news.TurnEvent;
import galaxy.plus.snapshot.Amount;
import galaxy.plus.snapshot.PlayerSight;
import galaxy.plus.snapshot.report.ReportLine.Importance;
import galaxy.race.RaceId;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Puts into words what happened in the turn that has just been played. Something concerns the player if their race took
 * part or was there, as in OpenGS, or if it happened at one of their planets. If their race has left the game, they
 * watch the others, and everything concerns them. What the player couldn't see is left out.
 */
public record LastTurn(GameContext game, RaceId player) {

	/**
	 * First the attacks, and then the rest.
	 */
	public TurnReport report() {
		Visibility sight = new PlayerSight(game, player).visibility();
		return new TurnReport(game.turn().number(), Stream.of(battles(sight), bombings(sight), others(sight)).flatMap(lines -> lines).toList());
	}

	/**
	 * A line for each race that fought.
	 */
	private Stream<ReportLine> battles(Visibility sight) {
		return game.battles().all().stream().filter(battle -> concernsPlayer(battle) || knowsEverything()).flatMap(battle -> battle.report().fighters().stream()
				.map(race -> new ReportLine(battle.planet(), sight, losses(battle.report(), race), importance(concernsPlayer(battle), hasPlayerLosses(battle.report())))));
	}

	private boolean concernsPlayer(PlanetBattle battle) {
		return isOwn(battle.planet()) || battle.report().sides().stream().anyMatch(side -> side.race().equals(player.value()));
	}

	private String losses(BattleReport report, String race) {
		long before = report.shipsBefore(race);
		return "Battle: %s lost %d of %d %s".formatted(race, before - report.shipsLeft(race), before, before == 1 ? "ship" : "ships");
	}

	/**
	 * Ships that are at the planet when the turn ends were there when it was bombed.
	 */
	private Stream<ReportLine> bombings(Visibility sight) {
		return game.bombings().all().stream()
				.filter(bombing -> concernsPlayer(bombing) || sight.identifies(bombing.planet()))
				.map(bombing -> new ReportLine(bombing.planet(), sight, damage(bombing), importance(concernsPlayer(bombing), isPlayer(bombing.owner()))));
	}

	private boolean concernsPlayer(Bombing bombing) {
		return isPlayer(bombing.owner()) || isPlayer(bombing.bomber());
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
	private Stream<ReportLine> others(Visibility sight) {
		Map<TurnEvent, Integer> ships = new LinkedHashMap<>();
		for (TurnEvent event : game.news().latest()) {
			switch (event) {
				case ShipsArrived arrival -> ships.merge(new ShipsArrived(arrival.owner(), arrival.design(), 1, arrival.planet()), arrival.ships(), Integer::sum);
				case PlanetSettled settled -> ships.put(settled, 0);
				case RaceLeft left -> ships.put(left, 0);
			}
		}
		return ships.entrySet().stream().filter(entry -> isKnown(entry.getKey(), sight)).map(entry -> line(entry.getKey(), entry.getValue(), sight));
	}

	private boolean isKnown(TurnEvent event, Visibility sight) {
		return switch (event) {
			case ShipsArrived arrival -> isPlayer(arrival.owner()) || isOwn(arrival.planet()) || sight.identifies(arrival.planet());
			case PlanetSettled settled -> isPlayer(settled.race()) || sight.identifies(settled.planet());
			case RaceLeft left -> true;
		};
	}

	private ReportLine line(TurnEvent event, int ships, Visibility sight) {
		return switch (event) {
			case ShipsArrived arrival -> new ReportLine(arrival.planet(), sight,
					"%s: %d x %s arrived".formatted(arrival.owner().raceId().value(), ships, arrival.design().name()),
					news(isPlayer(arrival.owner()) || isOwn(arrival.planet())));
			case PlanetSettled settled -> new ReportLine(settled.planet(), sight,
					"%s has settled this planet".formatted(settled.race().raceId().value()), news(isPlayer(settled.race())));
			case RaceLeft left -> new ReportLine("%s has left the game".formatted(left.race().raceId().value()));
		};
	}

	private boolean hasPlayerLosses(BattleReport report) {
		return report.shipsLeft(player.value()) < report.shipsBefore(player.value());
	}

	private Importance importance(boolean concernsPlayer, boolean isDamage) {
		return isDamage ? Importance.URGENT : news(concernsPlayer);
	}

	private Importance news(boolean concernsPlayer) {
		return concernsPlayer || isWatching() ? Importance.OWN : Importance.OTHERS;
	}

	private boolean knowsEverything() {
		return isWatching() || game.victory().isOver();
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
