package io.github.forgestove.flexconfig.foundation.toml;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
class TomlTableTest {
	@Test
	void newTableIsEmptyAndReturnsNullForMissingKeys() {
		var table = new TomlTable();
		Assertions.assertTrue(table.isEmpty());
		Assertions.assertFalse(table.containsKey("missing"));
		Assertions.assertNull(table.get("missing"));
		Assertions.assertNull(table.getTable("missing"));
		Assertions.assertNull(table.getComment("missing"));
		Assertions.assertTrue(table.entrySet().isEmpty());
	}
	@Test
	void setAndGetPreserveInsertionOrder() {
		var table = new TomlTable();
		table.set("b", 2);
		table.set("a", 1);
		Assertions.assertFalse(table.isEmpty());
		Assertions.assertTrue(table.containsKey("b"));
		Assertions.assertEquals(2, table.get("b"));
		Assertions.assertEquals(List.of("b", "a"), table.entrySet().stream().map(Entry::getKey).toList());
	}
	@Test
	void setRejectsNullKeyAndNullValue() {
		var table = new TomlTable();
		Assertions.assertThrows(NullPointerException.class, () -> table.set(null, 1));
		Assertions.assertThrows(NullPointerException.class, () -> table.set("a", null));
		Assertions.assertTrue(table.isEmpty());
	}
	@Test
	void entrySetIsUnmodifiableView() {
		var table = new TomlTable();
		table.set("a", 1);
		var entries = table.entrySet();
		Assertions.assertThrows(UnsupportedOperationException.class, entries::clear);
		table.set("b", 2);
		Assertions.assertEquals(2, entries.size());
	}
	@Test
	void getTableReturnsChildTableOrNullForScalar() {
		var table = new TomlTable();
		var child = new TomlTable();
		child.set("x", 1);
		table.set("child", child);
		table.set("scalar", 5);
		Assertions.assertSame(child, table.getTable("child"));
		Assertions.assertNull(table.getTable("scalar"));
	}
	@Test
	void setPathCreatesMissingIntermediateTables() {
		var table = new TomlTable();
		table.setPath(List.of("a", "b", "c"), 5);
		var a = table.getTable("a");
		Assertions.assertNotNull(a);
		var b = a.getTable("b");
		Assertions.assertNotNull(b);
		Assertions.assertEquals(5, b.get("c"));
		table.setPath(List.of("a", "b", "c"), 6);
		Assertions.assertEquals(6, b.get("c"));
		table.setPath(List.of("a", "b", "d"), 7);
		Assertions.assertEquals(6, b.get("c"));
		Assertions.assertEquals(7, b.get("d"));
		Assertions.assertEquals(List.of("c", "d"), b.entrySet().stream().map(Entry::getKey).toList());
	}
	@Test
	void setPathRejectsEmptyPathAndNonTableIntermediate() {
		var table = new TomlTable();
		var empty = Assertions.assertThrows(IllegalArgumentException.class, () -> table.setPath(List.of(), 1));
		Assertions.assertEquals("path is empty", empty.getMessage());
		table.set("a", 5);
		var conflict = Assertions.assertThrows(IllegalArgumentException.class, () -> table.setPath(List.of("a", "b"), 1));
		Assertions.assertEquals("'a' is not a table", conflict.getMessage());
		Assertions.assertEquals(5, table.get("a"));
	}
	@Test
	void removeDropsValueAndItsComment() {
		var table = new TomlTable();
		table.set("a", 1);
		table.setComment("a", "comment");
		Assertions.assertEquals("comment", table.getComment("a"));
		Assertions.assertEquals(1, table.remove("a"));
		Assertions.assertNull(table.get("a"));
		Assertions.assertFalse(table.containsKey("a"));
		Assertions.assertNull(table.getComment("a"));
		Assertions.assertNull(table.remove("a"));
	}
	@Test
	void removePathPrunesEmptyParentTables() {
		var table = new TomlTable();
		table.setPath(List.of("a", "b", "c"), 1);
		table.setPath(List.of("a", "b", "d"), 2);
		table.removePath(List.of("a", "b", "c"));
		var a = table.getTable("a");
		Assertions.assertNotNull(a);
		var b = a.getTable("b");
		Assertions.assertNotNull(b);
		Assertions.assertFalse(b.containsKey("c"));
		Assertions.assertEquals(2, b.get("d"));
		table.removePath(List.of("a", "b", "d"));
		Assertions.assertTrue(table.isEmpty());
	}
	@Test
	void removePathIgnoresMissingPathsAndEmptyPath() {
		var table = new TomlTable();
		table.set("scalar", 5);
		table.setPath(List.of("a", "b"), 1);
		table.removePath(List.of());
		table.removePath(List.of("missing"));
		table.removePath(List.of("missing", "deep"));
		table.removePath(List.of("scalar", "deep"));
		Assertions.assertEquals(5, table.get("scalar"));
		table.removePath(List.of("a", "missing"));
		var a = table.getTable("a");
		Assertions.assertNotNull(a);
		Assertions.assertNotNull(a.get("b"));
	}
	@Test
	void commentsCanBeSetReadAndOverwritten() {
		var table = new TomlTable();
		table.setComment("key", " first");
		Assertions.assertEquals(" first", table.getComment("key"));
		table.setComment("key", " second");
		Assertions.assertEquals(" second", table.getComment("key"));
		Assertions.assertNull(table.getComment("other"));
	}
	@Test
	void setPathOnExistingTableThenListsKeysInOrder() {
		var table = new TomlTable();
		table.setPath(List.of("t", "k"), "v");
		table.set("other", new ArrayList<>(List.of(1)));
		Assertions.assertEquals(List.of("t", "other"), table.entrySet().stream().map(Entry::getKey).toList());
		var t = table.getTable("t");
		Assertions.assertNotNull(t);
		Assertions.assertEquals("v", t.get("k"));
	}
}
