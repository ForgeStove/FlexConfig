package io.github.forgestove.flexconfig.foundation.toml;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
class TomlParserTest {
	private static TomlParseException assertParseFails(String text) {
		return Assertions.assertThrows(TomlParseException.class, () -> TomlParser.parse(text));
	}
	@Test
	void parsesBasicScalarTypesFromToml() {
		var table = TomlParser.parse("""
			name = "flex"
			enabled = true
			disabled = false
			small = 42
			negative = -7
			underscored = 1_000_000
			large = 3000000000
			hex = 0xFF
			octal = 0o755
			binary = 0b1010_0101
			pi = 3.14
			exponent = 1e6
			""");
		Assertions.assertEquals("flex", table.get("name"));
		Assertions.assertEquals(Boolean.TRUE, table.get("enabled"));
		Assertions.assertEquals(Boolean.FALSE, table.get("disabled"));
		Assertions.assertEquals(42, table.get("small"));
		Assertions.assertEquals(-7, table.get("negative"));
		Assertions.assertEquals(1_000_000, table.get("underscored"));
		Assertions.assertEquals(3_000_000_000L, table.get("large"));
		Assertions.assertEquals(255, table.get("hex"));
		Assertions.assertEquals(493, table.get("octal"));
		Assertions.assertEquals(165, table.get("binary"));
		Assertions.assertEquals(3.14, table.get("pi"));
		Assertions.assertEquals(1_000_000.0, table.get("exponent"));
	}
	@Test
	void parsesStringsWithEscapesLiteralStringsAndMultilineForms() {
		var table = TomlParser.parse("""
			escaped = "a\\nb\\tc\\"d\\\\e"
			unicode = "\\u4E2D\\u6587"
			literal = 'C:\\temp\\file'
			basic_multi = \"""
			first
			second\"""
			literal_multi = '''
			raw\\nline'''
			""");
		Assertions.assertEquals("a\nb\tc\"d\\e", table.get("escaped"));
		Assertions.assertEquals("中文", table.get("unicode"));
		Assertions.assertEquals("C:\\temp\\file", table.get("literal"));
		Assertions.assertEquals("first\nsecond", table.get("basic_multi"));
		Assertions.assertEquals("raw\\nline", table.get("literal_multi"));
	}
	@Test
	void parsesSpecialFloatingPointValues() {
		var table = TomlParser.parse("""
			pos_inf = inf
			explicit_pos_inf = +inf
			neg_inf = -inf
			not_a_number = nan
			plus_nan = +nan
			minus_nan = -nan
			""");
		Assertions.assertEquals(Double.POSITIVE_INFINITY, table.get("pos_inf"));
		Assertions.assertEquals(Double.POSITIVE_INFINITY, table.get("explicit_pos_inf"));
		Assertions.assertEquals(Double.NEGATIVE_INFINITY, table.get("neg_inf"));
		Assertions.assertTrue(Double.isNaN((Double) table.get("not_a_number")));
		Assertions.assertTrue(Double.isNaN((Double) table.get("plus_nan")));
		Assertions.assertTrue(Double.isNaN((Double) table.get("minus_nan")));
	}
	@Test
	void parsesArraysInlineTablesAndMultilineArraysWithComments() {
		var table = TomlParser.parse("""
			numbers = [1, 2, 3]
			empty = []
			nested = [[1, 2], [3]]
			mixed = ["a", 'b']
			trailing = [
				1,
				2, # trailing comment
			]
			point = { x = 1, y = 2 }
			empty_inline = {}
			""");
		Assertions.assertEquals(List.of(1, 2, 3), table.get("numbers"));
		Assertions.assertEquals(List.of(), table.get("empty"));
		Assertions.assertEquals(List.of(List.of(1, 2), List.of(3)), table.get("nested"));
		Assertions.assertEquals(List.of("a", "b"), table.get("mixed"));
		Assertions.assertEquals(List.of(1, 2), table.get("trailing"));
		var point = Assertions.assertInstanceOf(TomlTable.class, table.get("point"));
		Assertions.assertEquals(1, point.get("x"));
		Assertions.assertEquals(2, point.get("y"));
		var emptyInline = Assertions.assertInstanceOf(TomlTable.class, table.get("empty_inline"));
		Assertions.assertTrue(emptyInline.isEmpty());
	}
	@Test
	void parsesTablesNestedTablesDottedKeysAndTableArrays() {
		var table = TomlParser.parse("""
			root_key = "top"
			
			[server]
			host = "localhost"
			port = 8080
			
			[server.tls]
			enabled = true
			
			[client]
			name = "cli"
			
			[[users]]
			name = "alice"
			role = "admin"
			
			[[users]]
			name = "bob"
			
			[owner]
			name = "x"
			address.city = "Paris"
			""");
		Assertions.assertEquals("top", table.get("root_key"));
		var server = table.getTable("server");
		Assertions.assertNotNull(server);
		Assertions.assertEquals("localhost", server.get("host"));
		Assertions.assertEquals(8080, server.get("port"));
		var tls = server.getTable("tls");
		Assertions.assertNotNull(tls);
		Assertions.assertEquals(Boolean.TRUE, tls.get("enabled"));
		var client = table.getTable("client");
		Assertions.assertNotNull(client);
		Assertions.assertEquals("cli", client.get("name"));
		var usersValue = table.get("users");
		Assertions.assertInstanceOf(List.class, usersValue);
		var users = (List<?>) usersValue;
		Assertions.assertEquals(2, users.size());
		var alice = Assertions.assertInstanceOf(TomlTable.class, users.getFirst());
		Assertions.assertEquals("alice", alice.get("name"));
		Assertions.assertEquals("admin", alice.get("role"));
		var bob = Assertions.assertInstanceOf(TomlTable.class, users.get(1));
		Assertions.assertEquals("bob", bob.get("name"));
		Assertions.assertNull(bob.get("role"));
		var owner = table.getTable("owner");
		Assertions.assertNotNull(owner);
		Assertions.assertEquals("x", owner.get("name"));
		var address = owner.getTable("address");
		Assertions.assertNotNull(address);
		Assertions.assertEquals("Paris", address.get("city"));
	}
	@Test
	void parsesTemporalValuesAsTomlTemporal() {
		var table = TomlParser.parse("""
			date = 2024-11-17
			time = 12:30:45
			fractional_time = 12:30:45.123
			datetime_t = 2024-11-17T12:30:45
			datetime_space = 2024-11-17 12:30:45
			datetime_utc = 2024-11-17T12:30:45Z
			datetime_offset = 2024-11-17T12:30:45+08:00
			""");
		Assertions.assertEquals(new TomlTemporal("2024-11-17"), table.get("date"));
		Assertions.assertEquals(new TomlTemporal("12:30:45"), table.get("time"));
		Assertions.assertEquals(new TomlTemporal("12:30:45.123"), table.get("fractional_time"));
		Assertions.assertEquals(new TomlTemporal("2024-11-17T12:30:45"), table.get("datetime_t"));
		Assertions.assertEquals(new TomlTemporal("2024-11-17 12:30:45"), table.get("datetime_space"));
		Assertions.assertEquals(new TomlTemporal("2024-11-17T12:30:45Z"), table.get("datetime_utc"));
		Assertions.assertEquals(new TomlTemporal("2024-11-17T12:30:45+08:00"), table.get("datetime_offset"));
	}
	@Test
	void skipsBomAtStartOfDocument() {
		var table = TomlParser.parse("\uFEFFkey = 1");
		Assertions.assertEquals(1, table.get("key"));
	}
	@Test
	void rejectsUnterminatedBasicString() {
		var exception = assertParseFails("a = \"abc");
		Assertions.assertEquals("line 1, column 9: unterminated string", exception.getMessage());
		Assertions.assertEquals(1, exception.line());
		Assertions.assertEquals(9, exception.column());
	}
	@Test
	void rejectsUnterminatedLiteralString() {
		var exception = assertParseFails("a = 'abc");
		Assertions.assertEquals("line 1, column 9: unterminated string", exception.getMessage());
	}
	@Test
	void rejectsUnterminatedMultilineString() {
		var exception = assertParseFails("a = \"\"\"abc");
		Assertions.assertEquals("line 1, column 11: unterminated multiline string", exception.getMessage());
	}
	@Test
	void rejectsUnterminatedArray() {
		var exception = assertParseFails("a = [1, 2");
		Assertions.assertEquals("line 1, column 10: expected ',' or ']'", exception.getMessage());
	}
	@Test
	void rejectsUnterminatedTableHeader() {
		var exception = assertParseFails("[server");
		Assertions.assertEquals("line 1, column 8: expected ']'", exception.getMessage());
		Assertions.assertEquals(8, exception.column());
	}
	@Test
	void rejectsMissingValueAfterEquals() {
		var exception = assertParseFails("key =");
		Assertions.assertEquals("line 1, column 6: expected a value", exception.getMessage());
	}
	@Test
	void rejectsInvalidScalarToken() {
		var exception = assertParseFails("a = hello");
		Assertions.assertEquals("line 1, column 5: invalid value 'hello'", exception.getMessage());
	}
	@Test
	void rejectsDuplicateKeyOnSecondLine() {
		var exception = assertParseFails("a = 1\na = 2");
		Assertions.assertEquals("line 2, column 1: duplicate key 'a'", exception.getMessage());
		Assertions.assertEquals(2, exception.line());
		Assertions.assertEquals(1, exception.column());
	}
	@Test
	void rejectsInvalidEscapeSequence() {
		var exception = assertParseFails("a = \"\\q\"");
		Assertions.assertEquals("line 1, column 7: invalid escape '\\q'", exception.getMessage());
	}
	@Test
	void rejectsIntegerOutOfRange() {
		var decimal = assertParseFails("a = 99999999999999999999");
		Assertions.assertEquals("line 1, column 5: integer out of range '99999999999999999999'", decimal.getMessage());
		var hex = assertParseFails("a = 0x1_0000_0000_0000_0000");
		Assertions.assertEquals("line 1, column 5: integer out of range '0x1_0000_0000_0000_0000'", hex.getMessage());
	}
	@Test
	void rejectsInlineTableSpanningMultipleLines() {
		var exception = assertParseFails("a = { b = 1\n c = 2 }");
		Assertions.assertEquals("line 1, column 12: inline table must stay on one line", exception.getMessage());
	}
	@Test
	void rejectsMissingCommaBetweenInlineTableEntries() {
		var exception = assertParseFails("a = { b = 1 c = 2 }");
		Assertions.assertEquals("line 1, column 13: expected ',' or '}'", exception.getMessage());
	}
	@Test
	void rejectsInvalidCalendarDateAsValue() {
		var exception = assertParseFails("d = 2024-02-30");
		Assertions.assertEquals("line 1, column 5: invalid value '2024-02-30'", exception.getMessage());
	}
	@Test
	void rejectsBareCarriageReturnLineEnding() {
		var exception = assertParseFails("a = 1\r");
		Assertions.assertEquals("line 1, column 7: bare carriage return", exception.getMessage());
	}
}
