package galaxy.plus.widgets.planet;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.Product;
import galaxy.plus.snapshot.PlanetOutput;
import galaxy.plus.snapshot.ProductionChoices;
import galaxy.plus.widgets.ChoiceList;
import galaxy.plus.widgets.Window;

import java.util.function.Consumer;

/**
 * Everything a planet can make, with the current production marked. A click on another one chooses it.
 */
public final class ProductionWidget extends Window {
	private final ChoiceList<PlanetOutput> list;

	public ProductionWidget(Consumer<Product> onChoose, Runnable onRoutes) {
		super("Production next turn");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		list = addChild(new ChoiceList<>(PlanetOutput::text, output -> onChoose.accept(output.product())));
		addChild(new Button("Cargo routes...")).addClickCommands(source -> onRoutes.run());
	}

	public void show(ProductionChoices choices) {
		list.show(choices.outputs(), choices.position());
	}
}
