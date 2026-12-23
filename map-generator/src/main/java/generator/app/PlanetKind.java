package generator.app;

/**
 * What a planet is on the map: a race's homeworld or daughter world, or a free planet
 * classed by size like {@link generator.classic.ClassicPlanetDistribution}.
 * Listed from most to least important.
 */
public enum PlanetKind {
	HOMEWORLD("homeworld", 'A'),
	DAUGHTER("daughter world", 'a'),
	SUPER_GIANT("super giant (2000+)", '@'),
	GIANT("giant (1000+)", '&'),
	NORMAL("normal (500+)", '+'),
	SMALL("small (10+)", '*'),
	ASTEROID("asteroid", '.');

	private final String label;
	private final char symbol;

	PlanetKind(String label, char symbol) {
		this.label = label;
		this.symbol = symbol;
	}

	public String label() {
		return label;
	}

	/**
	 * Map symbol of free planets; homeworlds and daughter worlds use their race letter instead.
	 */
	public char symbol() {
		return symbol;
	}
}
