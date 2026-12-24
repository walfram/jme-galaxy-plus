package galaxy;

/**
 * How a race treats another one. The other race may treat it differently.
 */
public enum Diplomacy {

	/** Attack everywhere. */
	WAR,
	/** Never attack. */
	PEACE,
	/** Attack only at planets of the race that declared it. */
	GUARD

}
