package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.row.BooleanRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ColorRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.EnumRow;
import io.github.forgestove.flexconfig.foundation.ui.row.NumberRow;
import io.github.forgestove.flexconfig.foundation.ui.row.PointRow;
import io.github.forgestove.flexconfig.foundation.ui.row.SliderRow;
import io.github.forgestove.flexconfig.foundation.ui.row.TextRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ValueRow;

import java.awt.Point;
import java.util.List;
import java.util.function.DoubleFunction;
class DefaultRowProviders {
	private DefaultRowProviders() {}
	static void apply() {
		RowRegistry.registerAnnotationProvider(
			DefaultRowProviders::color,
			node -> node.getValueType() == Integer.class,
			ColorValue.class
		);
		RowRegistry.registerPredicateProvider(DefaultRowProviders::slider, node -> node.getSliderRange() != null && isSliderType(node.getValueType()));
		RowRegistry.registerPredicateProvider(DefaultRowProviders::collection, node -> node.getValueType() == List.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::booleanRow, Boolean.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::integerRow, Integer.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::longRow, Long.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::floatRow, Float.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::doubleRow, Double.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::byteRow, Byte.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::shortRow, Short.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::characterRow, Character.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::stringRow, String.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::pointRow, Point.class);
		RowRegistry.registerTypeProvider(DefaultRowProviders::enumRow, Enum.class);
	}
	private static boolean isSliderType(Class<?> type) {
		return type == Integer.class || type == Long.class || type == Float.class || type == Double.class;
	}
	private static List<ConfigRow> row(ConfigRow row, int depth) {
		row.setDepth(depth);
		row.stableKey(row instanceof ValueRow valueRow ? valueRow.node() : row);
		return List.of(row);
	}
	private static List<ConfigRow> color(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new ColorRow(ctx, node), depth);
	}
	private static List<ConfigRow> slider(RowContext ctx, ValueConfigNode node, int depth) {
		var type = node.getValueType();
		DoubleFunction<Object> converter;
		if (type == Integer.class) converter = value -> (int) Math.round(value);
		else if (type == Long.class) converter = Math::round;
		else if (type == Float.class) converter = value -> (float) value;
		else converter = value -> value;
		return row(new SliderRow(ctx, node, converter), depth);
	}
	private static List<ConfigRow> collection(RowContext ctx, ValueConfigNode node, int depth) {
		return CollectionRows.rows(ctx, node, depth);
	}
	private static List<ConfigRow> booleanRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new BooleanRow(ctx, node), depth);
	}
	private static List<ConfigRow> integerRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new NumberRow(ctx, node, DefaultRowProviders::parseInt, DefaultRowProviders::integerText, String::valueOf), depth);
	}
	private static List<ConfigRow> longRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new NumberRow(ctx, node, DefaultRowProviders::parseLong, DefaultRowProviders::longText, String::valueOf), depth);
	}
	private static List<ConfigRow> floatRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new NumberRow(ctx, node, DefaultRowProviders::parseFloat, DefaultRowProviders::floatText, String::valueOf), depth);
	}
	private static List<ConfigRow> doubleRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new NumberRow(ctx, node, DefaultRowProviders::parseDouble, DefaultRowProviders::doubleText, String::valueOf), depth);
	}
	private static List<ConfigRow> byteRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new NumberRow(ctx, node, DefaultRowProviders::parseByte, DefaultRowProviders::integerText, String::valueOf), depth);
	}
	private static List<ConfigRow> shortRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new NumberRow(ctx, node, DefaultRowProviders::parseShort, DefaultRowProviders::integerText, String::valueOf), depth);
	}
	private static List<ConfigRow> characterRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(
			new TextRow(
				ctx,
				node,
				text -> text.isEmpty() ? '\0' : text.charAt(0),
				text -> text.length() <= 1,
				value -> value == null || (Character) value == '\0' ? "" : String.valueOf(value),
				1
			),
			depth
		);
	}
	private static List<ConfigRow> stringRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new TextRow(ctx, node, text -> text, text -> true, String::valueOf), depth);
	}
	private static List<ConfigRow> pointRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new PointRow(ctx, node), depth);
	}
	private static List<ConfigRow> enumRow(RowContext ctx, ValueConfigNode node, int depth) {
		return row(new EnumRow(ctx, node), depth);
	}
	private static boolean isZero(String text) {
		return text.isEmpty() || text.equals("-");
	}
	private static Object parseInt(String text) {
		return isZero(text) ? 0 : Integer.parseInt(text);
	}
	private static boolean integerText(String text) {
		return isZero(text) || text.matches("-?\\d*");
	}
	private static Object parseLong(String text) {
		return isZero(text) ? 0L : Long.parseLong(text);
	}
	private static boolean longText(String text) {
		return isZero(text) || text.matches("-?\\d*");
	}
	private static Object parseFloat(String text) {
		return isZero(text) ? 0F : Float.parseFloat(text);
	}
	private static boolean floatText(String text) {
		return isZero(text) || text.matches("-?\\d*(\\.\\d*)?");
	}
	private static Object parseDouble(String text) {
		return isZero(text) ? 0D : Double.parseDouble(text);
	}
	private static boolean doubleText(String text) {
		return isZero(text) || text.matches("-?\\d*(\\.\\d*)?");
	}
	private static Object parseByte(String text) {
		return isZero(text) ? (byte) 0 : Byte.parseByte(text);
	}
	private static Object parseShort(String text) {
		return isZero(text) ? (short) 0 : Short.parseShort(text);
	}
}
