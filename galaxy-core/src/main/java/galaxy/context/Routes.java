package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import common.JsonChildren;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Cargo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The cargo routes of all planets. A planet has at most one for each kind of cargo.
 */
public final class Routes {
	private final List<Route> routes = new ArrayList<>();

	public Routes(List<Route> routes) {
		routes.forEach(this::set);
	}

	public Routes() {
		this(List.of());
	}

	public Routes(JsonNode src, Planets planets) {
		this(new JsonChildren(src, "routes").items().map(json -> new Route(json, planets)).toList());
	}

	/**
	 * Replaces the planet's route for this kind of cargo, if there is one.
	 */
	public void set(Route route) {
		cancel(route.source(), route.cargo());
		routes.add(route);
	}

	/**
	 * Changes nothing if there is no such route.
	 */
	public void cancel(Planet source, Cargo cargo) {
		routes.removeIf(route -> route.source().equals(source) && route.cargo().isSameKindAs(cargo));
	}

	/**
	 * Ends all routes from the planet, because nobody is left there.
	 */
	public void abandon(Planet source) {
		routes.removeIf(route -> route.source().equals(source));
	}

	/**
	 * In the order they are served.
	 */
	public List<Route> from(Planet source) {
		return routes.stream()
				.filter(route -> route.source().equals(source))
				.sorted(Comparator.comparingInt(Route::priority))
				.toList();
	}

	/**
	 * Whether any planet of the race has a route for this kind of cargo to the destination.
	 */
	public boolean lead(Race race, Cargo cargo, Planet destination) {
		return routes.stream().anyMatch(route -> route.cargo().isSameKindAs(cargo)
				&& route.destination().equals(destination)
				&& route.source().owner().filter(race::equals).isPresent());
	}

	public void serializeTo(ArrayNode target) {
		routes.forEach(route -> route.serializeTo(target.addObject()));
	}
}
