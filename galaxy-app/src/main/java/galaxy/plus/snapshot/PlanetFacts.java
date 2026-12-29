package galaxy.plus.snapshot;

import galaxy.race.RaceId;

import java.util.List;

/**
 * A planet in words and numbers. What a free planet can't have is left out, and what the player doesn't know.
 */
public record PlanetFacts(PlanetSnapshot planet) {

	public String title() {
		return "Planet " + planet.name();
	}

	public List<Fact> lines() {
		return planet.details().map(this::known).orElseGet(this::unknown);
	}

	private List<Fact> known(PlanetDetails details) {
		return details.owner().map(owner -> inhabited(owner, details)).orElseGet(() -> free(details));
	}

	private List<Fact> unknown() {
		return List.of(new Fact("Owner", "unknown"), position());
	}

	private List<Fact> inhabited(RaceId owner, PlanetDetails details) {
		return List.of(
				new Fact("Owner", owner.value()),
				position(),
				number("Size", details.size()),
				number("Resources", details.resources()),
				number("Population", details.population()),
				number("Industry", details.industry()),
				number("Colonists", details.colonists()),
				number("Capital", details.capital()),
				number("Materials", details.materials()),
				new Fact("Produces", details.output().map(PlanetOutput::name).orElse("nothing"))
		);
	}

	private List<Fact> free(PlanetDetails details) {
		return List.of(
				new Fact("Owner", "none"),
				position(),
				number("Size", details.size()),
				number("Resources", details.resources()),
				number("Materials", details.materials())
		);
	}

	private Fact position() {
		return new Fact("Position", "%s : %s".formatted(new Amount(planet.coordinates().x()).text(), new Amount(planet.coordinates().y()).text()));
	}

	private Fact number(String name, double value) {
		return new Fact(name, new Amount(value).text());
	}
}
