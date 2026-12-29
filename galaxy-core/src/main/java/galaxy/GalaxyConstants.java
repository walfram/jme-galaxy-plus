package galaxy;

/**
 * Fixed numbers of the game's rules, in one place. Values come from OpenGS: its own
 * {@code GalaxyConstants}, or {@code game.properties} where noted.
 */
public final class GalaxyConstants {
	/** Turns a race may miss after its last order before it has to leave the game; {@code Quit.Turns}. */
	public static final int TURNS_WITHOUT_ORDERS = 10;
	/** The same for a race that has never given an order; {@code Quit.OnStart}. */
	public static final int TURNS_WITHOUT_FIRST_ORDER = 6;
	/** Full turns a race still plays after its player asked to quit; {@code Quit.Broadcast}. */
	public static final int TURNS_BEFORE_QUITTING = 3;

	/** Speed of a ship that is nothing but engines, at tech level 1. */
	public static final double SHIP_BASE_SPEED = 20.0;
	/** How far from its own planets a race can send ships, per engine level; {@code Galaxy.MaxDistanceToSend}. */
	public static final double SENDING_RANGE = 40.0;
	/** How far from its own planets a race notices unknown ships, per engine level; {@code Galaxy.MaxDistanceToView}. */
	public static final double VIEWING_RANGE = 30.0;
	/** A ship group with less than this left to travel has arrived; {@code Utils.HALFLIMIT}. */
	public static final double ARRIVAL_DISTANCE = 0.005;
	/** Cargo per ship and positions closer than this are the same; bigger than any rounding error. */
	public static final double ROUNDING_TOLERANCE = 1e-9;
	/** The bigger this is, the less a big cargo bay gains over several small ones. */
	public static final double CARGO_MAGIC = 20.0;
	/**
	 * How much more cargo than fits, or than is on board, may be asked for, per ship, to allow for
	 * rounding. The excess isn't moved. {@code Utils.HALFLIMIT + EPSILON} in OpenGS's {@code LoadShips}.
	 */
	public static final double CARGO_ALLOWANCE = 0.0051;
	/** The least cargo that can be loaded or unloaded by order, per ship; {@code Utils.LIMIT - EPSILON}. */
	public static final double SMALLEST_CARGO = 0.0099;
	/** Cargo per ship too small to stay on board when the rest is unloaded; {@code Utils.HALFLIMIT}. */
	public static final double CARGO_REMAINDER = 0.005;
	/** Mass of a ship whose shields count at exactly their own strength. */
	public static final double DEFENCE_BASE_MASS = 30.0;
	public static final double DEFENCE_MASS_DEGREE = 1.0 / 3.0;
	/** Attack at which bombing is twice as strong as the guns alone. */
	public static final double BOMBING_MAGIC = 100.0;

	/** Population carried by one unit of colonists. */
	public static final double COLONISTS_PACK_RATIO = 8.0;
	/** Share of the population added each turn; {@code Galaxy.PIP}, which is 8 percent. */
	public static final double POPULATION_GROWTH = 0.08;

	/** Population that gives a race one vote; {@code VOTE_SCALE}. */
	public static final double POPULATION_PER_VOTE = 1000.0;

	/** Share of a planet's effort that comes from its industry; the rest comes from its population. */
	public static final double INDUSTRY_EFFORT = 0.75;
	public static final double POPULATION_EFFORT = 0.25;

	/** Effort to raise any tech by one level; the tech costs in {@code game.properties}. */
	public static final double TECH_COST = 5000.0;
	/** The biggest ratio a tech can have in a science; OpenGS's {@code DefineScience}. */
	public static final double MAX_SCIENCE_RATIO = 1_000_000_000.0;
	/** Effort to turn one unit of materials into capital. */
	public static final double CAPITAL_COST = 5.0;
	/** Effort to turn one unit of materials into ships. */
	public static final double SHIP_COST = 10.0;
	/**
	 * Effort added when building ships, so that a ship short by a rounding error is still finished;
	 * {@code Utils.HALFLIMIT}.
	 */
	public static final double SHIP_EFFORT_ALLOWANCE = 0.005;

	private GalaxyConstants() {
	}
}
