package galaxy.news;

/**
 * Something players may want to know about, apart from battles and bombings, which have reports of their own.
 */
public sealed interface TurnEvent permits ShipsArrived, PlanetSettled, RaceLeft {
}
