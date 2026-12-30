package galaxy.plus.widgets.map;

import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.FillMode;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.component.SpringGridLayout;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.Amount;
import galaxy.plus.snapshot.DiplomacyFacts;
import galaxy.plus.snapshot.Policy;
import galaxy.plus.snapshot.RaceSnapshot;
import galaxy.plus.widgets.TableColumn;
import galaxy.plus.widgets.TableList;
import galaxy.plus.widgets.Window;
import galaxy.race.RaceId;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The races in the game with their votes. A click on one chooses it, and the buttons below decide how the player treats
 * it and whether it gets the player's votes.
 */
public final class DiplomacyWidget extends Window {
	private static final float NOTE_WIDTH = 440f;

	private final TableList<RaceSnapshot> table;
	private final Label advice = new Label("", new ElementId("dim.label"));
	private final Label vote = new Label("", new ElementId("dim.label"));
	private final Map<Policy, Button> policies = new EnumMap<>(Policy.class);
	private final Button giveVotes;

	private DiplomacyFacts facts;
	private Optional<RaceId> marked = Optional.empty();

	public DiplomacyWidget(DiplomacyFacts facts, BiConsumer<RaceId, Policy> onDeclare, Consumer<RaceId> onVote, Runnable onClose) {
		super("Diplomacy");
		this.facts = facts;
		// clicks beside the lines are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);
		table = addChild(new TableList<>(List.of(
				new TableColumn<>("Race", 110f, HAlignment.Left, race -> race.id().value()),
				new TableColumn<>("Planets", 60f, HAlignment.Right, race -> String.valueOf(race.planets())),
				new TableColumn<>("Votes", 70f, HAlignment.Right, race -> new Amount(race.votes()).text()),
				new TableColumn<>("Received", 80f, HAlignment.Right, race -> new Amount(race.votesReceived()).text()),
				new TableColumn<>("   Policy", 70f, HAlignment.Left, race -> "   " + race.treatment()),
				new TableColumn<>("Your votes", 80f, HAlignment.Left, race -> race.isVotedFor() ? "given" : "")
		), race -> mark(race.id())));

		advice.setMaxWidth(NOTE_WIDTH);
		addChild(advice);
		Container orders = addChild(new Container(new SpringGridLayout(Axis.X, Axis.Y, FillMode.Even, FillMode.Even)));
		for (Policy policy : Policy.values()) {
			Button button = orders.addChild(new Button(policy.label()));
			button.addClickCommands(source -> marked.ifPresent(race -> onDeclare.accept(race, policy)));
			policies.put(policy, button);
		}
		giveVotes = orders.addChild(new Button("Give votes"));
		giveVotes.addClickCommands(source -> marked.ifPresent(onVote));

		vote.setMaxWidth(NOTE_WIDTH);
		addChild(vote);
		addChild(new Button("Close")).addClickCommands(source -> onClose.run());
		refresh();
	}

	public void show(DiplomacyFacts next) {
		facts = next;
		refresh();
	}

	private void mark(RaceId race) {
		marked = Optional.of(race);
		refresh();
	}

	private void refresh() {
		Optional<RaceSnapshot> chosen = marked.flatMap(facts::race);
		table.show(facts.races(), chosen.map(facts.races()::indexOf));
		advice.setText(facts.advice(chosen));
		policies.forEach((policy, button) -> button.setEnabled(facts.canDeclare(policy, chosen)));
		giveVotes.setEnabled(facts.canVoteFor(chosen));
		vote.setText(facts.vote());
	}
}
