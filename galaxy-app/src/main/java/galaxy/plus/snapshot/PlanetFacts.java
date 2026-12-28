package galaxy.plus.snapshot;

import galaxy.race.RaceId;

import java.util.List;

/**
 * A planet in words and numbers. What a free planet can't have is left out.
 */
public record PlanetFacts(PlanetSnapshot planet) {

	public String title() {
		return "Planet " + planet.name();
	}

	public List<Fact> lines() {
		return planet.owner().map(this::inhabited).orElseGet(this::free);
	}

	private List<Fact> inhabited(RaceId owner) {
		return List.of(
				new Fact("Owner", owner.value()),
				position(),
				number("Size", planet.size()),
				number("Resources", planet.resources()),
				number("Population", planet.population()),
				number("Industry", planet.industry()),
				number("Colonists", planet.colonists()),
				number("Capital", planet.capital()),
				number("Materials", planet.materials()),
				new Fact("Produces", planet.output().map(PlanetOutput::name).orElse("nothing"))
		);
	}

	private List<Fact> free() {
		return List.of(
				new Fact("Owner", "none"),
				position(),
				number("Size", planet.size()),
				number("Resources", planet.resources()),
				number("Materials", planet.materials())
		);
	}

	private Fact position() {
		return new Fact("Position", "%s : %s".formatted(new Amount(planet.coordinates().x()).text(), new Amount(planet.coordinates().y()).text()));
	}

	private Fact number(String name, double value) {
		return new Fact(name, new Amount(value).text());
	}
}
