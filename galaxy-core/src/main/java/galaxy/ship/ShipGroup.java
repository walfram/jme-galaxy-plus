package galaxy.ship;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Cargo;
import galaxy.cargo.EmptyCargo;

public final class ShipGroup {

	private final ShipGroupId shipGroupId;
	private final Race owner;
	private ShipType type;

	private int groupSize;
	private TechLevels techLevels;
	private Cargo cargo;

	public ShipGroup(ShipGroupId shipGroupId, Race owner, ShipType type, int groupSize, TechLevels techLevels, Cargo cargo) {
		this.shipGroupId = shipGroupId;
		this.owner = owner;
		this.type = type;
		this.groupSize = groupSize;
		this.techLevels = techLevels;
		this.cargo = cargo;
	}

	public ShipGroup(Race owner, ShipType type, int groupSize, TechLevels techLevels) {
		this(
				new ShipGroupId(),
				owner,
				type,
				groupSize,
				techLevels,
				new EmptyCargo()
		);
	}

	public ShipGroup(Race owner, ShipType type) {
		this(owner, type, 1, new TechLevels());
	}

	public ShipGroup(Race owner, ShipType type, TechLevels techLevels) {
		this(owner, type, 1, techLevels);
	}

	public ShipGroup(Race owner, ShipType type, int groupSize) {
		this(owner, type, groupSize, new TechLevels());
	}

	/**
	 * Some ships of another group, with their share of its cargo.
	 */
	public ShipGroup(ShipGroup source, long count) {
		this(
				source.shipGroupId(),
				source.owner(),
				source.type(),
				(int) count,
				source.techLevels,
				source.cargo().share((double) count / source.groupSize())
		);
	}

	@Override
	public String toString() {
		return "ShipGroup(type=%s, size=%s)".formatted(type, groupSize);
	}

	/**
	 * What a player reads for the group, such as "3 x Cruiser". Several groups can have the same.
	 */
	public String label() {
		return "%d x %s".formatted(groupSize, type.name());
	}

	public void load(Cargo cargo) {
		this.cargo = cargoAfterLoading(cargo);
	}

	/**
	 * Loads goods of one kind from the planet: the given quantity, or less if there isn't enough in stock or
	 * no more fits. An empty group loads nothing if it would be next to nothing.
	 *
	 * @param wanted what to load; its own quantity doesn't matter
	 */
	public void loadFrom(Planet planet, Cargo wanted, double most) {
		cargoAfterLoading(wanted.share(0.0));
		double quantity = Math.min(most, Math.min(planet.stockOf(wanted).quantity(), availableCapacity()));
		double needed = cargo instanceof EmptyCargo ? GalaxyConstants.CARGO_REMAINDER * groupSize : 0.0;
		if (quantity > needed) {
			load(planet.withdraw(wanted, quantity));
		}
	}

	/**
	 * What the group would carry after loading the given cargo. Changes nothing, so it can be used
	 * to check a load before taking the cargo from a planet.
	 *
	 * @throws IllegalArgumentException if the cargo doesn't fit or the group carries another kind
	 */
	public Cargo cargoAfterLoading(Cargo added) {
		double available = availableCapacity();

		if (added.quantity() > available) {
			throw new IllegalArgumentException("Cargo capacity exceeded, available %s, requested %s".formatted(available, added.quantity()));
		}

		return cargo.combinedWith(added)
				.orElseThrow(() -> new IllegalArgumentException("Cannot load different cargo types"));
	}

	/**
	 * The group loses ships together with the cargo they carry. A group can't lose all its ships this
	 * way; {@link galaxy.context.ShipGroups#lose} removes it instead.
	 */
	public void loseShips(int ships) {
		if (ships < 0 || ships >= groupSize) {
			throw new IllegalArgumentException("%s can't lose %d ships and stay a group".formatted(this, ships));
		}
		int left = groupSize - ships;
		cargo = cargo.share((double) left / groupSize);
		groupSize = left;
	}

	/**
	 * Whether every ship of both groups is the same: owner, type, tech levels and cargo.
	 */
	public boolean hasSameShipsAs(ShipGroup other) {
		return owner.equals(other.owner)
				&& type.equals(other.type)
				&& techLevels.equals(other.techLevels)
				&& cargo.combinedWith(other.cargo).isPresent()
				&& Math.abs(cargoPerShip() - other.cargoPerShip()) < GalaxyConstants.ROUNDING_TOLERANCE;
	}

	/**
	 * Takes in all ships of a group with the same ships, and their cargo. The other group must not be
	 * used any more.
	 */
	public void join(ShipGroup other) {
		if (other == this || !hasSameShipsAs(other)) {
			throw new IllegalArgumentException("%s can't join %s, it isn't another group with the same ships".formatted(other, this));
		}
		cargo = cargo.combinedWith(other.cargo).orElseThrow();
		groupSize += other.groupSize;
	}

	private double cargoPerShip() {
		return cargo.quantity() / groupSize;
	}

	/**
	 * Some ships leave with their cargo and form a new group. This one keeps the rest.
	 */
	public ShipGroup splitOff(int ships, ShipGroupId newId) {
		if (ships < 1 || ships >= groupSize) {
			throw new IllegalArgumentException("Cannot split %d ships off %s, both groups need at least one".formatted(ships, this));
		}
		ShipGroup separated = new ShipGroup(newId, owner, type, ships, techLevels, cargo.share((double) ships / groupSize));
		loseShips(ships);
		return separated;
	}

	/**
	 * The same ships with their cargo as a group of another race. It takes the place of this one, which must
	 * not be used any more, and keeps its ID.
	 *
	 * @param sameType this group's ship type, as the new owner calls it
	 */
	public ShipGroup givenTo(Race newOwner, ShipType sameType) {
		return new ShipGroup(shipGroupId, newOwner, sameType, groupSize, techLevels, cargo);
	}

	public ShipGroupId shipGroupId() {
		return shipGroupId;
	}

	public Race owner() {
		return owner;
	}

	/**
	 * The race has given its ship type another name.
	 */
	public void renameType(String newName) {
		type = type.renamed(newName);
	}

	public ShipType type() {
		return type;
	}

	public int groupSize() {
		return groupSize;
	}

	public TechLevels techLevels() {
		return techLevels;
	}

	public double mass() {
		double cargoTech = techLevels.cargo().value();
		if (cargoTech <= 0.0) {
			return type.mass();
		}

		return type.mass() + cargoPerShip() / cargoTech;
	}

	public double speed() {
		return GalaxyConstants.SHIP_BASE_SPEED * techLevels.engines().value() * type.engines().size() / mass();
	}

	/**
	 * Raises the group to the given levels where its design has the component. Never lowers a level.
	 */
	public void upgrade(TechLevels available) {
		this.techLevels = type.upgraded(techLevels, available);
	}

	/**
	 * What a planet gets if the whole group is taken apart.
	 *
	 * @param reached the levels the owner has researched
	 */
	public Salvage salvage(TechLevels reached) {
		return new Salvage(type, groupSize, cargo, reached);
	}

	public double cargoCapacity() {
		return groupSize * type.cargoBay().capacity(techLevels.cargo());
	}

	/**
	 * Capacity not yet taken by the loaded cargo. Never negative, though a rounding error can leave a full group
	 * with a little more than fits.
	 */
	public double availableCapacity() {
		return Math.max(0.0, cargoCapacity() - cargo.quantity());
	}

	public Cargo cargo() {
		return cargo;
	}

	public double attackValue() {
		return type.weapons().caliber() * techLevels.weapons().value();
	}

	public double defenceValue() {
		return type.shields().size() * techLevels.shields().value() * Math.pow(GalaxyConstants.DEFENCE_BASE_MASS / mass(), GalaxyConstants.DEFENCE_MASS_DEGREE);
	}

	public double bombingValue() {
		return attackValue() * type.weapons().guns() * groupSize * (1.0 + Math.sqrt(attackValue() / GalaxyConstants.BOMBING_MAGIC));
	}

	/**
	 * Takes part of the cargo off, or all of it if hardly anything would stay on board.
	 */
	public Cargo unload(double quantity) {
		if (cargo.quantity() <= quantity + GalaxyConstants.CARGO_REMAINDER * groupSize) {
			return unload();
		}
		double fraction = quantity / cargo.quantity();
		Cargo unloaded = cargo.share(fraction);
		cargo = cargo.share(1.0 - fraction);
		return unloaded;
	}

	public Cargo unload() {
		Cargo unloaded = cargo;
		this.cargo = new EmptyCargo();
		return unloaded;
	}

	public void serializeTo(ObjectNode target) {
		shipGroupId.serializeTo(target);
		target.put("owner", owner.raceId().value());
		target.put("type", type.name());
		target.put("size", groupSize);
		techLevels.serializeTo(target.putObject("tech"));
		cargo.serializeTo(target);
	}
}
