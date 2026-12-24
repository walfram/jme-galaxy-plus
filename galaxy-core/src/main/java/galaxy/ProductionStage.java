package galaxy;

/**
 * When a production runs within a turn. The stages run in this order, each on all planets before
 * the next one starts, so research doesn't improve ships built in the same turn.
 */
public enum ProductionStage {
	/** Capital, materials and ships. */
	GOODS,
	RESEARCH
}
