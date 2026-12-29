package galaxy.news;

import galaxy.Race;

/**
 * A race left the game, because it lost everything, asked to quit or was silent for too long.
 */
public record RaceLeft(Race race) implements TurnEvent {
}
