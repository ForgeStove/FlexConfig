package io.github.forgestove.flexconfig.foundation.toml;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map.Entry;
import java.util.Set;
import java.util.stream.Collectors;
class TomlRoundTripTest {
	private static final String SOURCE = """
		title = "round trip"
		escaped = "line1\\nline2"
		ratio = 0.125
		nan = nan
		inf = inf
		long_value = 3000000000
		date = 2024-11-17
		flags = [true, false]
		counts = [1, 2, 3]
		point = { x = 1, y = 2 }
		
		[server]
		host = "localhost"
		port = 8080
		
		[server.tls]
		enabled = true
		
		[[users]]
		name = "alice"
		
		[[users]]
		name = "bob"
		""";
	private static void assertTableEquals(TomlTable expected, TomlTable actual) {
		Set<String> expectedKeys = expected.entrySet().stream().map(Entry::getKey).collect(Collectors.toUnmodifiableSet());
		Set<String> actualKeys = actual.entrySet().stream().map(Entry::getKey).collect(Collectors.toUnmodifiableSet());
		Assertions.assertEquals(expectedKeys, actualKeys);
		for (var key : expectedKeys) assertValueEquals(expected.get(key), actual.get(key), key);
	}
	private static void assertValueEquals(Object expected, Object actual, String path) {
		if (expected instanceof TomlTable expectedTable) {
			var actualTable = Assertions.assertInstanceOf(TomlTable.class, actual, path);
			assertTableEquals(expectedTable, actualTable);
		} else if (expected instanceof List<?> expectedList) {
			Assertions.assertInstanceOf(List.class, actual, path);
			var actualList = (List<?>) actual;
			Assertions.assertEquals(expectedList.size(), actualList.size(), path);
			for (var index = 0; index < expectedList.size(); index++)
				assertValueEquals(expectedList.get(index), actualList.get(index), path + "[" + index + "]");
		} else Assertions.assertEquals(expected, actual, path);
	}
	@Test
	void parseWriteParsePreservesAllValuesAndNormalizesOutput() {
		var parsed = TomlParser.parse(SOURCE);
		var writer = new TomlWriter();
		var written = writer.writeToString(parsed);
		var reparsed = TomlParser.parse(written);
		assertTableEquals(parsed, reparsed);
		Assertions.assertEquals(written, writer.writeToString(reparsed));
		Assertions.assertTrue(written.contains("[point]\n\tx = 1\n\ty = 2\n"), written);
		Assertions.assertTrue(written.contains("\n[server]\n\thost = \"localhost\"\n\tport = 8080\n"), written);
		Assertions.assertTrue(written.contains("\n[server.tls]\n\tenabled = true\n"), written);
		Assertions.assertEquals(new TomlTemporal("2024-11-17"), reparsed.get("date"));
		Assertions.assertEquals(3_000_000_000L, reparsed.get("long_value"));
		Assertions.assertEquals(Double.POSITIVE_INFINITY, reparsed.get("inf"));
		Assertions.assertTrue(Double.isNaN((Double) reparsed.get("nan")));
	}
}
