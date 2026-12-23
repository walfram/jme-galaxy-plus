package galaxy.battle.app;

import galaxy.battle.report.BattleReport;
import galaxy.battle.report.BattleReportJson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Fights one battle between the races and fleets set in the config, and logs the statistics, the
 * groups before and after, and the battle protocol.
 * <p>
 * Settings come from the bundled {@code battle.properties}; pass the path of another properties
 * file to lay its values over them:
 * {@code ./gradlew :galaxy-battle:run --args="my-battle.properties"}
 */
public final class BattleSimulatorApp {
	private static final Logger log = LoggerFactory.getLogger(BattleSimulatorApp.class);

	private BattleSimulatorApp() {
	}

	public static void main(String[] args) {
		BattleConfig config;
		try {
			config = BattleConfig.fromArgs(args);
		} catch (IllegalArgumentException e) {
			log.error(e.getMessage());
			log.error("Usage: battle-simulator [properties-file]");
			System.exit(1);
			return;
		}

		log.info("Config: {}", String.join(", then ", config.sources()));
		log.info("");

		BattleReport report = new BattleSimulation(config).fight();
		for (String line : new BattleText(config, report).lines()) {
			log.info(line);
		}

		config.reportFile().ifPresent(file -> {
			Path target = file.toAbsolutePath().normalize();
			try {
				if (target.getParent() != null) {
					Files.createDirectories(target.getParent());
				}
				new BattleReportJson().save(report, target);
			} catch (IOException | UncheckedIOException e) {
				log.error("Cannot save the battle report to {}: {}", target, e.getMessage());
				System.exit(1);
			}
			log.info("");
			log.info("Battle report saved to {}", target);
		});
	}
}
