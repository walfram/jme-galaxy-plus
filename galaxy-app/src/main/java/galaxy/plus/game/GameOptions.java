package galaxy.plus.game;

/**
 * What the player chooses for a new game.
 *
 * @param races          including the player's own
 * @param planetsPerRace including the homeworld and its daughter worlds
 */
public record GameOptions(int races, int planetsPerRace) {
}
