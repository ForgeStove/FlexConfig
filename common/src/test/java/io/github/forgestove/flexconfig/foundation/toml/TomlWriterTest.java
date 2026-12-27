package io.github.forgestove.flexconfig.foundation.toml;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

class TomlWriterTest {
	private final TomlWriter writer = new TomlWriter();
	@Test
	void writesScalarsInInsertionOrderWithTabs() {
		var table = new TomlTable();
		table.set("name", "Flex");
		table.set("enabled", true);
		table.set("count", 42);
		table.set("ratio", 1.5);
		Assertions.assertEquals(
			"\tname = \"Flex\"\n\tenabled = true\n\tcount = 42\n\tratio = 1.5\n",
			writer.writeToString(table)
		);
	}
	@Test
	void writesSpecialFloatingPointLiterals() {
		var table = new TomlTable();
		table.set("d_nan", Double.NaN);
		table.set("d_pos", Double.POSITIVE_INFINITY);
		table.set("d_neg", Double.NEGATIVE_INFINITY);
		table.set("f_nan", Float.NaN);
		table.set("f_pos", Float.POSITIVE_INFINITY);
		table.set("f_neg", Float.NEGATIVE_INFINITY);
		table.set("f_val", 2.5f);
		Assertions.assertEquals(
			"\td_nan = nan\n\td_pos = inf\n\td_neg = -inf\n\tf_nan = nan\n\tf_pos = inf\n\tf_neg = -inf\n\tf_val = 2.5\n",
			writer.writeToString(table)
		);
	}
	@Test
	void writesEscapedAndControlCharactersInStrings() {
		var table = new TomlTable();
		table.set("text", "\"\\\b\t\n\f\r\u0001\u007F");
		Assertions.assertEquals(
			"\ttext = \"\\\"\\\\\\b\\t\\n\\f\\r\\u0001\\u007F\"\n",
			writer.writeToString(table)
		);
		Assertions.assertEquals("\"simple\"", TomlWriter.quote("simple"));
		Assertions.assertEquals("\"中文\"", TomlWriter.quote("中文"));
	}
	@Test
	void writesFieldAndTableCommentsAboveTheirEntries() {
		var root = new TomlTable();
		root.set("a", 1);
		root.set("b", 2);
		root.setComment("a", " first line\n second line");
		root.setComment("b", " inline");
		var server = new TomlTable();
		server.set("host", "localhost");
		root.set("server", server);
		root.setComment("server", " server section");
		Assertions.assertEquals(
			"\t# first line\n\t# second line\n\ta = 1\n\t# inline\n\tb = 2\n\n# server section\n[server]\n\thost = \"localhost\"\n",
			writer.writeToString(root)
		);
	}
	@Test
	void writesNestedTablesEmptyTablesAndSectionsWithBlankLines() {
		var root = new TomlTable();
		root.set("empty", new TomlTable());
		var server = new TomlTable();
		server.set("host", "localhost");
		var tls = new TomlTable();
		tls.set("enabled", true);
		server.set("tls", tls);
		root.set("server", server);
		Assertions.assertEquals(
			"\tempty = {}\n\n[server]\n\thost = \"localhost\"\n\n[server.tls]\n\tenabled = true\n",
			writer.writeToString(root)
		);
	}
	@Test
	void writesInlineArraysAndTableArraysWithSingleComment() {
		var root = new TomlTable();
		root.set("numbers", List.of(1, 2, 3));
		root.set("empty", new ArrayList<String>());
		var alice = new TomlTable();
		alice.set("name", "alice");
		var bob = new TomlTable();
		bob.set("name", "bob");
		root.set("users", List.of(alice, bob));
		root.setComment("users", " list of users");
		Assertions.assertEquals(
			"\tnumbers = [1, 2, 3]\n\tempty = []\n\n# list of users\n[[users]]\n\tname = \"alice\"\n\n[[users]]\n\tname = \"bob\"\n",
			writer.writeToString(root)
		);
	}
	@Test
	void writesInlineTableInsideMixedArray() {
		var item = new TomlTable();
		item.set("id", 1);
		var root = new TomlTable();
		root.set("mixed", List.of(item, "text"));
		var written = writer.writeToString(root);
		Assertions.assertEquals("\tmixed = [{ id = 1 }, \"text\"]\n", written);
		var reparsed = TomlParser.parse(written);
		var mixedValue = reparsed.get("mixed");
		Assertions.assertInstanceOf(List.class, mixedValue);
		var mixed = (List<?>) mixedValue;
		Assertions.assertEquals(2, mixed.size());
		var table = Assertions.assertInstanceOf(TomlTable.class, mixed.get(0));
		Assertions.assertEquals(1, table.get("id"));
		Assertions.assertEquals("text", mixed.get(1));
	}
	@Test
	void quotesKeysAndPathsThatAreNotBareKeys() {
		var root = new TomlTable();
		root.set("bare_key-1", 1);
		root.set("needs space", 2);
		root.set("dot.key", 3);
		var nested = new TomlTable();
		nested.set("x", 4);
		root.set("parent key", nested);
		Assertions.assertEquals(
			"\tbare_key-1 = 1\n\t\"needs space\" = 2\n\t\"dot.key\" = 3\n\n[\"parent key\"]\n\tx = 4\n",
			writer.writeToString(root)
		);
	}
	@Test
	void writesHexIntsAsRgbAndArgbColors() {
		var table = new TomlTable();
		table.set("rgb", new TomlHexInt(0x112233, false));
		table.set("rgb_lower", new TomlHexInt(0xabcdef, false));
		table.set("rgb_high_bits_masked", new TomlHexInt(0xFF8040C0, false));
		table.set("argb", new TomlHexInt(0xFF8040C0, true));
		table.set("argb_opaque", new TomlHexInt(0x00112233, true));
		Assertions.assertEquals(
			"\trgb = 0x112233\n\trgb_lower = 0xABCDEF\n\trgb_high_bits_masked = 0x8040C0\n\targb = 0xFF8040C0\n\targb_opaque = 0x00112233\n",
			writer.writeToString(table)
		);
	}
	@Test
	void writesTemporalValuesAsRawText() {
		var table = new TomlTable();
		table.set("date", new TomlTemporal("2024-11-17"));
		table.set("datetime", new TomlTemporal("2024-11-17T12:30:45+08:00"));
		Assertions.assertEquals(
			"\tdate = 2024-11-17\n\tdatetime = 2024-11-17T12:30:45+08:00\n",
			writer.writeToString(table)
		);
	}
	@Test
	void writesCharactersEnumsAndIntegralTypes() {
		enum Mode { FAST }
		var table = new TomlTable();
		table.set("character", 'x');
		table.set("mode", Mode.FAST);
		table.set("byte_value", (byte) 1);
		table.set("short_value", (short) 2);
		table.set("long_value", 1234567890123L);
		Assertions.assertEquals(
			"\tcharacter = \"x\"\n\tmode = \"FAST\"\n\tbyte_value = 1\n\tshort_value = 2\n\tlong_value = 1234567890123\n",
			writer.writeToString(table)
		);
	}
	@Test
	void writesTableToFileAtomicallyAndLeavesNoTemporaryFile(@TempDir Path tempDir) throws IOException {
		var table = new TomlTable();
		table.set("name", "Flex");
		table.set("desc", "中文配置");
		var target = tempDir.toAbsolutePath().resolve("config.toml");
		writer.write(table, target);
		Assertions.assertEquals(writer.writeToString(table), Files.readString(target, StandardCharsets.UTF_8));
		try (var files = Files.list(tempDir)) {
			Assertions.assertEquals(List.of(target), files.toList());
		}
	}
	@Test
	void rejectsUnsupportedValueType() {
		var table = new TomlTable();
		table.set("bad", new Object());
		var exception = Assertions.assertThrows(IllegalArgumentException.class, () -> writer.writeToString(table));
		Assertions.assertEquals("unsupported value type: java.lang.Object", exception.getMessage());
	}
}
