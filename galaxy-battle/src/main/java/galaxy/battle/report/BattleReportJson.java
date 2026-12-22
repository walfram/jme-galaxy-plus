package galaxy.battle.report;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Saves a {@link BattleReport} as JSON and loads it back.
 */
public final class BattleReportJson {
	private static final ObjectMapper MAPPER = new ObjectMapper()
			.enable(SerializationFeature.INDENT_OUTPUT)
			.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

	private BattleReportJson() {
	}

	public static String write(BattleReport report) {
		try {
			return MAPPER.writeValueAsString(report);
		} catch (JsonProcessingException e) {
			throw new IllegalStateException("Cannot write battle report as JSON", e);
		}
	}

	public static BattleReport read(String json) {
		try {
			return MAPPER.readValue(json, BattleReport.class);
		} catch (JsonProcessingException e) {
			throw new IllegalArgumentException("Not a valid battle report: " + e.getOriginalMessage(), e);
		}
	}

	public static void save(BattleReport report, Path file) {
		try {
			Files.writeString(file, write(report), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot save battle report to " + file, e);
		}
	}

	public static BattleReport load(Path file) {
		try {
			return read(Files.readString(file, StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot load battle report from " + file, e);
		}
	}
}
