package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.UnsupportedTypeRow;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
public final class RowRegistry {
	private static final Map<Priority, List<Entry>> PROVIDERS = new EnumMap<>(Priority.class);
	static {
		for (var priority : Priority.values()) PROVIDERS.put(priority, new ArrayList<>());
		DefaultRowProviders.apply();
	}
	private RowRegistry() {}
	public static List<ConfigRow> get(RowContext ctx, ValueConfigNode node, int depth) {
		for (var priority : Priority.values())
			for (var entry : PROVIDERS.get(priority))
				if (entry.predicate().test(node)) return entry.provider().provide(ctx, node, depth);
		var row = new UnsupportedTypeRow(ctx, node, depth);
		row.stableKey(node);
		return List.of(row);
	}
	@SafeVarargs
	public static void registerAnnotationProvider(
		RowProvider provider,
		Predicate<ValueConfigNode> predicate,
		Class<? extends Annotation>... annotations
	) {
		for (var annotation : annotations)
			register(
				Priority.FIRST,
				provider,
				node -> predicate.test(node) && node.getField() != null && node.getField().isAnnotationPresent(annotation)
			);
	}
	public static void registerPredicateProvider(RowProvider provider, Predicate<ValueConfigNode> predicate) {
		register(Priority.NORMAL, provider, predicate);
	}
	public static void registerTypeProvider(RowProvider provider, Class<?>... types) {
		for (var type : types) register(Priority.LAST, provider, node -> type.isAssignableFrom(node.getValueType()));
	}
	private static void register(Priority priority, RowProvider provider, Predicate<ValueConfigNode> predicate) {
		PROVIDERS.get(priority).add(new Entry(predicate, provider));
	}
	private enum Priority {
		FIRST,
		NORMAL,
		LAST
	}
	private record Entry(Predicate<ValueConfigNode> predicate, RowProvider provider) {}
}
