package galaxy.context;

import galaxy.Planet;
import galaxy.battle.report.BattleReport;

/**
 * A battle fought at a planet.
 */
public record PlanetBattle(Planet planet, BattleReport report) {
}
