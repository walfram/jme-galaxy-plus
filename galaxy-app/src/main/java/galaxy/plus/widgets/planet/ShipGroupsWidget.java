package galaxy.plus.widgets.planet;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Checkbox;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.Goods;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.plus.snapshot.draft.ShipCount;
import galaxy.plus.snapshot.ships.FleetFacts;
import galaxy.plus.snapshot.ships.GiftOffer;
import galaxy.plus.snapshot.ships.Scrapping;
import galaxy.plus.snapshot.ships.ShipGroupFacts;
import galaxy.plus.snapshot.ships.ShipSelection;
import galaxy.plus.snapshot.ships.Upgrades;
import galaxy.plus.widgets.ChoiceList;
import galaxy.plus.widgets.NumberField;
import galaxy.plus.widgets.Window;
import galaxy.ship.ShipGroupId;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The ship groups at a planet. The player chooses one of their own, and how many of its ships to
 * send, load, unload, upgrade, scrap, give away or put into a fleet. If the group is in a fleet, they can also do this
 * with the whole fleet.
 */
public final class ShipGroupsWidget extends Window {
	private static final float WIDTH = 270f;
	// everything below must fit into the window too
	private static final int MOST_GROUPS = 7;

	private final ChoiceList<ShipGroupSnapshot> list = new ChoiceList<>(ShipGroupSnapshot::text, this::choose, MOST_GROUPS);
	private final Label none = new Label("No ships here", new ElementId("dim.label"));
	private final Container orders = new Container();
	private final Container ships = new Container();
	private final NumberField count = new NumberField("", () -> change(-1), () -> change(1));
	private final Label all = new Label("");
	private final Checkbox whole = new Checkbox("Whole fleet");
	private final Button send = new Button("Send...");
	private final Button stay = new Button("Let them stay");
	private final Button scrap = new Button("Scrap...");
	private final Button give = new Button("Give...");
	private final Container cargo = new Container();
	private final Map<Goods, Button> load = new EnumMap<>(Goods.class);
	private final Button unload = new Button("Unload");
	private final FleetWidget fleet;
	private final UpgradeWidget upgrades;
	private final ScrapWidget confirmation;
	private final GiftWidget gifts;
	private final Label message = new Label("");

	private ShipGroupFacts facts = new ShipGroupFacts();
	// the fleet the box is ticked for
	private Optional<String> wholeFleet = Optional.empty();
	// what the player is asked about now
	private Optional<Scrapping> asked = Optional.empty();
	private Optional<GiftOffer> offered = Optional.empty();

	public ShipGroupsWidget(ShipOrders player, FleetOrders admiral) {
		super("Ship groups");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		message.setMaxWidth(WIDTH);

		orders.addChild(ships);
		ships.addChild(new Label("Ships"));
		ships.addChild(count, 1);
		whole.addClickCommands(source -> switchWholeFleet());
		Container buttons = orders.addChild(new Container());
		buttons.addChild(send).addClickCommands(source -> order(player::send, admiral::sendFleet));
		buttons.addChild(stay, 1).addClickCommands(source -> chosen().map(ShipGroupSnapshot::id).ifPresent(player::stay));
		buttons.addChild(scrap, 2).addClickCommands(source -> askToScrap());
		buttons.addChild(give, 3).addClickCommands(source -> askWhoGetsThem());

		Container goods = cargo.addChild(new Container());
		goods.addChild(new Label("Load"));
		for (Goods kind : Goods.values()) {
			Button button = goods.addChild(new Button(kind.label()), kind.ordinal() + 1);
			button.addClickCommands(source -> order((group, number) -> player.load(group, number, kind), member -> admiral.loadFleet(member, kind)));
			load.put(kind, button);
		}
		cargo.addChild(unload).addClickCommands(source -> order(player::unload, admiral::unloadFleet));

		fleet = new FleetWidget(admiral, this::withShips,
				name -> order((group, number) -> admiral.joinFleet(group, number, name), member -> admiral.mergeFleet(member, name)));
		upgrades = new UpgradeWidget(target -> order((group, number) -> player.upgrade(group, number, target), member -> admiral.upgradeFleet(member, target)));
		confirmation = new ScrapWidget(() -> order(player::scrap, admiral::scrapFleet), this::askNothing);
		gifts = new GiftWidget(race -> order((group, number) -> player.give(group, number, race), member -> admiral.giveFleet(member, race)), this::askNothing);
	}

	/**
	 * Does something with the chosen group and the number of ships that was typed.
	 */
	private void withShips(BiConsumer<ShipGroupId, Integer> order) {
		chosen().ifPresent(group -> count(group).number().ifPresent(number -> order.accept(group.id(), number)));
	}

	/**
	 * Does something with the whole fleet if the box is ticked, and otherwise with the number of ships that was typed.
	 */
	private void order(BiConsumer<ShipGroupId, Integer> forShips, Consumer<ShipGroupId> forFleet) {
		if (wholeFleet.isPresent()) {
			chosen().map(ShipGroupSnapshot::id).ifPresent(forFleet);
		} else {
			withShips(forShips);
		}
	}

	/**
	 * The chosen group stays chosen if it is still there. Otherwise it is the first one the player can do
	 * something with.
	 */
	public void show(ShipGroupFacts next) {
		show(next, chosen().map(ShipGroupSnapshot::id));
	}

	/**
	 * Chooses the given group, if it is there.
	 */
	public void show(ShipGroupFacts next, ShipGroupId group) {
		show(next, Optional.of(group));
	}

	private void show(ShipGroupFacts next, Optional<ShipGroupId> wanted) {
		facts = next;
		askNothing();
		List<ShipGroupId> ids = facts.groups().stream().map(ShipGroupSnapshot::id).toList();
		Optional<Integer> marked = wanted.filter(ids::contains).map(ids::indexOf)
				.or(() -> Stream.of(facts.sendable(), facts.carriers(), facts.own()).flatMap(List::stream).findFirst().map(facts.groups()::indexOf));
		list.show(facts.groups(), marked);

		List.of(none, list, orders, cargo, fleet, upgrades, confirmation, gifts, message).forEach(this::removeChild);
		addChild(facts.groups().isEmpty() ? none : list);
		if (!facts.own().isEmpty()) {
			addChild(orders);
		}
		if (!facts.carriers().isEmpty()) {
			addChild(cargo);
		}
		chosen().ifPresent(this::choose);
	}

	public void tell(String text) {
		message.setText(text);
		addChild(message);
	}

	/**
	 * Enables what can be done with the group and the number of ships that was typed.
	 */
	public void refresh() {
		Optional<ShipSelection> selected = selected();
		send.setEnabled(selected.filter(facts::canSend).isPresent());
		load.forEach((goods, button) -> button.setEnabled(selected.filter(ships -> facts.canLoad(ships, goods)).isPresent()));
		unload.setEnabled(selected.filter(facts::canUnload).isPresent());
		stay.setEnabled(chosen().filter(facts.sendable()::contains).flatMap(ShipGroupSnapshot::journey).isPresent());
		scrap.setEnabled(scrapping().isPresent());
		give.setEnabled(gift().isPresent());

		Optional<FleetFacts> membership = chosen().flatMap(facts::fleet);
		membership.ifPresent(found -> chosen().ifPresent(group -> fleet.show(group.id(), found, selected.isPresent() && wholeFleet.isEmpty())));
		placeWholeFleet(membership.flatMap(FleetFacts::name).isPresent());

		// the questions are about these ships only
		asked = asked.filter(scrapping().stream().toList()::contains);
		offered = offered.filter(gift().stream().toList()::contains);
		Optional<Upgrades> levels = chosen().filter(group -> asked.isEmpty() && offered.isEmpty())
				.flatMap(group -> facts.upgrades(selected.orElseGet(() -> new ShipSelection(group, 0))));
		levels.ifPresent(upgrades::show);
		// a question takes the place of the upgrades
		place(fleet, membership.isPresent());
		place(upgrades, levels.isPresent());
		place(confirmation, asked.isPresent());
		place(gifts, offered.isPresent());
	}

	private void place(Panel part, boolean isShown) {
		if (!isShown) {
			removeChild(part);
		} else if (!hasChild(part)) {
			addChild(part);
		}
	}

	private void placeWholeFleet(boolean isShown) {
		if (isShown && !ships.hasChild(whole)) {
			ships.addChild(whole, 2);
		} else if (!isShown) {
			ships.removeChild(whole);
		}
	}

	private void askNothing() {
		asked = Optional.empty();
		offered = Optional.empty();
	}

	private void askWhoGetsThem() {
		askNothing();
		offered = gift();
		offered.ifPresent(gifts::show);
	}

	private Optional<GiftOffer> gift() {
		return selected().flatMap(facts::gift);
	}

	private void askToScrap() {
		askNothing();
		asked = scrapping();
		asked.ifPresent(confirmation::show);
	}

	private Optional<Scrapping> scrapping() {
		return selected().flatMap(facts::scrapping);
	}

	private Optional<ShipGroupSnapshot> chosen() {
		return list.chosen();
	}

	/**
	 * The ships that the next order is for. Empty if the number that was typed makes no sense.
	 */
	private Optional<ShipSelection> selected() {
		return chosen().flatMap(group -> wholeFleet.isPresent()
				? facts.wholeFleet(group)
				: count(group).number().map(number -> new ShipSelection(group, number)));
	}

	private void choose(ShipGroupSnapshot group) {
		// ships outside the fleet are a new choice
		wholeFleet = wholeFleet.filter(fleet -> group.fleet().filter(fleet::equals).isPresent());
		whole.setChecked(wholeFleet.isPresent());
		count.show(new ShipCount(group.ships()).text());
		// the number of ships in a fleet is not for the player to change
		List.of(count, all).forEach(ships::removeChild);
		facts.wholeFleet(group).filter(fleet -> wholeFleet.isPresent()).ifPresentOrElse(fleet -> {
			all.setText("all " + fleet.ships());
			// the rows below stay where they are
			all.setPreferredSize(count.getPreferredSize());
			ships.addChild(all, 1);
		}, () -> ships.addChild(count, 1));
		refresh();
	}

	/**
	 * Orders are for ships of a single group again.
	 */
	public void untickWholeFleet() {
		whole.setChecked(false);
		switchWholeFleet();
	}

	private void switchWholeFleet() {
		wholeFleet = chosen().filter(group -> whole.isChecked()).flatMap(ShipGroupSnapshot::fleet);
		chosen().ifPresent(this::choose);
	}

	private void change(int by) {
		chosen().ifPresent(group -> count.show(count(group).changed(by).text()));
	}

	private ShipCount count(ShipGroupSnapshot group) {
		return new ShipCount(count.text(), group.ships());
	}
}
