package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonNumber;
import galaxy.bombing.BombingResult;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.context.Races;
import galaxy.planet.*;
import galaxy.race.RaceId;

import java.util.Optional;
import java.util.random.RandomGenerator;

public final class Planet {
	private final PlanetId planetId;
	private final Coordinates coordinates;
	private Size size;
	private final Resources resources;

	private final CappedPopulation population;
	private final CappedIndustry industry;

	private Materials materials;
	private String name;
	private Optional<Race> owner;
	private double spentEffort;

	public Planet(JsonNode src, Races raceIndex) {
		this(
				new PlanetId(src),
				new Coordinates(src.required("coordinates")),
				new Size(src),
				new Resources(src),
				new PopulationOf(src),
				new IndustryOf(src),
				new Materials(new JsonNumber(src, "materials").amountOrZero()),
				src.hasNonNull("raceId")
						? Optional.of(raceIndex.raceById(new RaceId(src)))
						: Optional.empty(),
				src.required("name").asText(),
				new JsonNumber(src, "spentEffort").amountOrZero()
		);
	}

	private Planet(PlanetId planetId, Coordinates coordinates, Size size, Resources resources, Population population, Industry industry, Materials materials, Optional<Race> owner, String name, double spentEffort) {
		this.planetId = planetId;
		this.coordinates = coordinates;
		this.size = size;
		this.resources = resources;
		this.population = new CappedPopulation(population, size);
		this.industry = new CappedIndustry(industry, this.population);
		this.materials = materials;
		this.name = name;
		this.owner = owner;
		this.spentEffort = spentEffort;
	}

	public Planet(PlanetId planetId, Coordinates coordinates, Size size, Resources resources, Population population, Industry industry) {
		this(
				planetId,
				coordinates,
				size,
				resources,
				population,
				industry,
				new Materials(),
				Optional.empty(),
				planetId.value(),
				0.0
		);
	}

	public Planet(Coordinates coordinates, Size size, Resources resources, Population population, Industry industry) {
		this(new PlanetId(), coordinates, size, resources, population, industry);
	}

	public Planet(Coordinates coordinates, Size size, Resources resources, Population population) {
		this(coordinates, size, resources, population, new IndustryOf());
	}

	public Planet(PlanetId planetId, Coordinates coordinates, Size size, Resources resources) {
		this(planetId, coordinates, size, resources, new PopulationOf(), new IndustryOf());
	}

	public Planet(Coordinates coordinates, Size size, Resources resources) {
		this(coordinates, size, resources, new PopulationOf(), new IndustryOf());
	}

	public PlanetId planetId() {
		return planetId;
	}

	public String name() {
		return name;
	}

	public boolean isNamed(String name) {
		return this.name.equals(name);
	}

	/**
	 * To keep names unique, use {@link galaxy.context.Planets#rename}.
	 */
	public void rename(String newName) {
		this.name = newName;
	}

	public Coordinates coordinates() {
		return coordinates;
	}

	public Size size() {
		return size;
	}

	public Resources resources() {
		return resources;
	}

	public Population population() {
		return population;
	}

	public void unloadColonists(Colonists colonists) {
		population.add(colonists);
	}

	public Colonists colonists() {
		return new Colonists(population.colonistsValue());
	}

	public Colonists withdrawColonists(double quantity) {
		return population.remove(new Colonists(quantity));
	}

	public void growPopulation() {
		population.grow();
	}

	public Industry industry() {
		return industry;
	}

	public Capital capital() {
		return new Capital(industry.capitalValue());
	}

	public void unloadCapital(Capital capital) {
		industry.add(capital);
	}

	public Capital withdrawCapital(double quantity) {
		return industry.remove(new Capital(quantity));
	}

	public Materials materials() {
		return materials;
	}

	public void unloadMaterials(Materials materials) {
		this.materials = this.materials.plus(materials);
	}

	public Materials withdrawMaterials(double quantity) {
		Materials withdrawn = new Materials(quantity);
		materials = materials.without(withdrawn);
		return withdrawn;
	}

	/**
	 * Stores what a ship group brought.
	 */
	public void unload(Cargo cargo) {
		switch (cargo) {
			case Colonists brought -> unloadColonists(brought);
			case Capital brought -> unloadCapital(brought);
			case Materials brought -> unloadMaterials(brought);
			case EmptyCargo nothing -> {
			}
		}
	}

	/**
	 * What the planet can give away of the same kind as the given cargo.
	 */
	public Cargo stockOf(Cargo wanted) {
		return switch (wanted) {
			case Colonists any -> colonists();
			case Capital any -> capital();
			case Materials any -> materials();
			case EmptyCargo nothing -> nothing;
		};
	}

	/**
	 * Takes goods from the stock, to put them on board of a ship group.
	 *
	 * @param wanted what to take; its own quantity doesn't matter
	 */
	public Cargo withdraw(Cargo wanted, double quantity) {
		return switch (wanted) {
			case Colonists any -> withdrawColonists(quantity);
			case Capital any -> withdrawCapital(quantity);
			case Materials any -> withdrawMaterials(quantity);
			case EmptyCargo nothing -> nothing;
		};
	}

	/**
	 * Spends the planet's effort on goods made of materials, such as capital or ships. Stored
	 * materials are used first; effort left over after that goes into both mining more materials and
	 * using them.
	 *
	 * @param effortPerUnit effort needed to turn one unit of materials into one unit of goods
	 * @return the amount of goods made
	 */
	public double manufacture(double effortPerUnit) {
		return manufacture(effortPerUnit, 0.0);
	}

	/**
	 * Same as {@link #manufacture(double)}, with a little effort added to make up for rounding errors.
	 *
	 * @param effortAllowance effort added to the planet's own
	 */
	public double manufacture(double effortPerUnit, double effortAllowance) {
		double made = manufacturable(effortPerUnit, effortAllowance);
		withdrawMaterials(Math.min(made, materials.quantity()));
		return made;
	}

	/**
	 * How much {@link #manufacture(double, double)} would make now. Changes nothing.
	 */
	public double manufacturable(double effortPerUnit, double effortAllowance) {
		double stored = materials.quantity();
		double effort = effort().value() + effortAllowance;
		double extra = effort - stored * effortPerUnit;

		return extra < 0.0
				? effort / effortPerUnit
				: stored + extra * resources.value() / (effortPerUnit * resources.value() + 1.0);
	}

	/**
	 * Bombs the planet by the rules of OpenGS's {@code DGBombingGenerator}. Destroyed industry becomes
	 * materials. If nobody survives, everything but the materials is gone, and so is the owner.
	 */
	public BombingResult bomb(double damage) {
		unloadMaterials(industry.destroy(damage));
		if (population.survives(damage)) {
			population.kill(damage);
			return BombingResult.DAMAGED;
		}

		clear();
		return BombingResult.WIPED;
	}

	/**
	 * Nobody is left. Everything but the materials is gone, and so is the owner.
	 */
	public void clear() {
		population.clear();
		industry.clear();
		owner = Optional.empty();
		spentEffort = 0.0;
	}

	/**
	 * The planet of a race that stopped playing blows up: it is cleared, and loses a random part of its size,
	 * at most as much as its effort.
	 */
	public void explode(RandomGenerator random) {
		size = new Size(Math.max(0.0, size.value() - effort().value() * random.nextDouble()));
		clear();
		population.shrinkTo(size);
	}

	public Optional<Race> owner() {
		return owner;
	}

	public void changeOwner(Race race) {
		this.owner = Optional.of(race);
	}

	@Override
	public boolean equals(Object object) {
		if (object == null)
			return false;

		if (object instanceof Planet planet) {
			return planetId.equals(planet.planetId);
		}

		return false;
	}

	@Override
	public int hashCode() {
		return planetId.hashCode();
	}

	/**
	 * The effort left for the rest of the turn.
	 */
	public Effort effort() {
		return new Effort(this, spentEffort);
	}

	/**
	 * Uses up effort of this turn. A planet can't spend more than all it has.
	 */
	public void spend(double effort) {
		spentEffort = Math.min(spentEffort + effort, new Effort(this).value());
	}

	/**
	 * The planet has its full effort again, for the next turn.
	 */
	public void restoreEffort() {
		spentEffort = 0.0;
	}

	public void serializeTo(ObjectNode target) {
		planetId.serializeTo(target);
		target.put("name", name);
		owner.ifPresent(race -> race.raceId().serializeTo(target));
		coordinates.serializeTo(target.putObject("coordinates"));
		size.serializeTo(target);
		resources.serializeTo(target);
		population.serializeTo(target);
		industry.serializeTo(target);
		target.put("materials", materials.quantity());
		target.put("spentEffort", spentEffort);
	}
}
