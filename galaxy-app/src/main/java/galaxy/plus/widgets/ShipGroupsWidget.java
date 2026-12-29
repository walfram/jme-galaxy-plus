package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.FleetFacts;
import galaxy.plus.snapshot.GiftOffer;
import galaxy.plus.snapshot.Goods;
import galaxy.plus.snapshot.Scrapping;
import galaxy.plus.snapshot.ShipCount;
import galaxy.plus.snapshot.ShipGroupFacts;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.plus.snapshot.Upgrades;
import galaxy.ship.ShipGroupId;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/**
 * The ship groups at a planet. The player chooses one of their own, and how many of its ships to
 * send, load, unload, upgrade, scrap, give away or put into a fleet.
 */
public final class ShipGroupsWidget extends Window {
	private static final float WIDTH = 270f;

	private final ChoiceList<ShipGroupSnapshot> list = new ChoiceList<>(ShipGroupSnapshot::text, this::choose);
	private final Label none = new Label("No ships here", new ElementId("dim.label"));
	private final Container orders = new Container();
	private final NumberField count = new NumberField("", () -> change(-1), () -> change(1));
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
	// what the player is asked about now
	private Optional<Scrapping> asked = Optional.empty();
	private Optional<GiftOffer> offered = Optional.empty();

	public ShipGroupsWidget(ShipOrders player, FleetOrders admiral) {
		super("Ship groups");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		message.setMaxWidth(WIDTH);

		Container ships = orders.addChild(new Container());
		ships.addChild(new Label("Ships"));
		ships.addChild(count, 1);
		Container buttons = orders.addChild(new Container());
		buttons.addChild(send).addClickCommands(source -> withShips(player::send));
		buttons.addChild(stay, 1).addClickCommands(source -> chosen().map(ShipGroupSnapshot::id).ifPresent(player::stay));
		buttons.addChild(scrap, 2).addClickCommands(source -> askToScrap());
		buttons.addChild(give, 3).addClickCommands(source -> askWhoGetsThem());

		Container goods = cargo.addChild(new Container());
		goods.addChild(new Label("Load"));
		for (Goods kind : Goods.values()) {
			Button button = goods.addChild(new Button(kind.label()), kind.ordinal() + 1);
			button.addClickCommands(source -> withShips((group, number) -> player.load(group, number, kind)));
			load.put(kind, button);
		}
		cargo.addChild(unload).addClickCommands(source -> withShips(player::unload));

		fleet = new FleetWidget(admiral, this::withShips);
		upgrades = new UpgradeWidget(target -> withShips((group, number) -> player.upgrade(group, number, target)));
		confirmation = new ScrapWidget(() -> withShips(player::scrap), this::askNothing);
		gifts = new GiftWidget(race -> withShips((group, number) -> player.give(group, number, race)),
				race -> chosen().map(ShipGroupSnapshot::id).ifPresent(group -> admiral.giveFleet(group, race)), this::askNothing);
	}

	/**
	 * Does something with the chosen group and the number of ships that was typed.
	 */
	private void withShips(BiConsumer<ShipGroupId, Integer> order) {
		chosen().ifPresent(group -> count(group).number().ifPresent(number -> order.accept(group.id(), number)));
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
		Optional<ShipGroupSnapshot> counted = chosen().filter(group -> count(group).number().isPresent());
		send.setEnabled(counted.filter(facts::canSend).isPresent());
		load.forEach((goods, button) -> button.setEnabled(counted.filter(group -> facts.canLoad(group, goods)).isPresent()));
		unload.setEnabled(counted.filter(facts::canUnload).isPresent());
		stay.setEnabled(chosen().filter(facts::canSend).flatMap(ShipGroupSnapshot::journey).isPresent());
		scrap.setEnabled(scrapping().isPresent());
		give.setEnabled(gift().isPresent());

		Optional<FleetFacts> membership = chosen().flatMap(facts::fleet);
		membership.ifPresent(found -> chosen().ifPresent(group -> fleet.show(group.id(), found, counted.isPresent())));

		// the questions are about these ships only
		asked = asked.filter(scrapping().stream().toList()::contains);
		offered = offered.filter(gift().stream().toList()::contains);
		Optional<Upgrades> levels = chosen().filter(group -> asked.isEmpty() && offered.isEmpty()).flatMap(group -> facts.upgrades(group, count(group).number().orElse(0)));
		levels.ifPresent(upgrades::show);
		// a question takes the place of the upgrades, and that about gifts also needs the place of the fleet
		place(fleet, membership.isPresent() && offered.isEmpty());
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
		return chosen().flatMap(group -> count(group).number().flatMap(number -> facts.gift(group, number)));
	}

	private void askToScrap() {
		askNothing();
		asked = scrapping();
		asked.ifPresent(confirmation::show);
	}

	private Optional<Scrapping> scrapping() {
		return chosen().flatMap(group -> count(group).number().flatMap(number -> facts.scrapping(group, number)));
	}

	private Optional<ShipGroupSnapshot> chosen() {
		return list.chosen();
	}

	private void choose(ShipGroupSnapshot group) {
		count.show(new ShipCount(group.ships()).text());
		refresh();
	}

	private void change(int by) {
		chosen().ifPresent(group -> count.show(count(group).changed(by).text()));
	}

	private ShipCount count(ShipGroupSnapshot group) {
		return new ShipCount(count.text(), group.ships());
	}
}
