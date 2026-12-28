package galaxy.plus.widgets;

import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.Product;
import galaxy.plus.snapshot.PlanetOutput;
import galaxy.plus.snapshot.ProductionChoices;

import java.util.function.Consumer;

/**
 * Everything a planet can make, with the current production marked. A click on another one chooses it.
 */
public final class ProductionWidget extends Window {
	private final ChoiceList<PlanetOutput> list;

	public ProductionWidget(Consumer<Product> onChoose) {
		super("Production next turn");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		list = addChild(new ChoiceList<>(PlanetOutput::text, output -> onChoose.accept(output.product())));
	}

	public void show(ProductionChoices choices) {
		list.show(choices.outputs(), choices.position());
	}
}
