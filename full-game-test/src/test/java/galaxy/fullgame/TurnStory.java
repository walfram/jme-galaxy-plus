package galaxy.fullgame;

/**
 * Tells what happens in one turn.
 */
interface TurnStory {
	/**
	 * All players have given their orders.
	 */
	void ordered();

	/**
	 * The turn has been carried out.
	 */
	void played();
}
