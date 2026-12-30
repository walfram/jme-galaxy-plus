package galaxy.plus.snapshot.draft;

import galaxy.Science;
import galaxy.Tech;
import galaxy.plus.snapshot.TechName;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A science the player is working on, just as they typed it, so it may make no sense yet.
 *
 * @param shares the text for each tech
 */
public record ScienceDraft(String name, Map<Tech, String> shares) {
	private static final String NUMBER = "\\d{1,6}(\\.\\d{1,6})?";

	public ScienceDraft {
		shares = Map.copyOf(shares);
	}

	/**
	 * The same for every tech, without a name.
	 */
	public ScienceDraft() {
		this("", Stream.of(Tech.values()).collect(Collectors.toMap(Function.identity(), tech -> "1")));
	}

	/**
	 * The shares of another science. It has no name, because two sciences can't share one.
	 */
	public ScienceDraft(Science source) {
		this("", source.ratios().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, share -> new PartSize(share.getValue()).text())));
	}

	public String text(Tech tech) {
		return shares.getOrDefault(tech, "0");
	}

	public ScienceDraft named(String newName) {
		return new ScienceDraft(newName, shares);
	}

	public ScienceDraft with(Tech tech, String text) {
		Map<Tech, String> changed = new EnumMap<>(Tech.class);
		changed.putAll(shares);
		changed.put(tech, text);
		return new ScienceDraft(name, changed);
	}

	/**
	 * With a bigger or smaller share of one tech, but never below 0.
	 */
	public ScienceDraft changed(Tech tech, int by) {
		return with(tech, new PartSize(Math.max(0.0, number(tech) + by)).text());
	}

	/**
	 * Why there can't be such a science, if there can't. Whether the name is still free is not checked here.
	 */
	public Optional<String> problem() {
		return new TypedName(name).problem()
				.or(() -> Stream.of(Tech.values()).filter(tech -> !isReadable(tech)).findFirst()
						.map(tech -> "%s must be a number, such as 0 or 2.5".formatted(new TechName(tech).text())))
				.or(() -> Stream.of(Tech.values()).allMatch(tech -> number(tech) == 0.0)
						? Optional.of("Give at least one tech a share above 0")
						: Optional.empty());
	}

	/**
	 * @throws IllegalArgumentException if there is a {@link #problem()} with the shares
	 */
	public Science science() {
		return new Science(new TypedName(name).value(), Stream.of(Tech.values()).collect(Collectors.toMap(Function.identity(), this::number)));
	}

	private boolean isReadable(Tech tech) {
		return text(tech).strip().matches(NUMBER);
	}

	/**
	 * What can't be read counts as 0.
	 */
	private double number(Tech tech) {
		return isReadable(tech) ? Double.parseDouble(text(tech).strip()) : 0.0;
	}
}
