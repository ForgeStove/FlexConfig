package io.github.forgestove.flexconfig.foundation.ui.compat;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
public class SearchMatcher {
	private static final boolean JECH = FlexConfigServices.PLATFORM.isModLoaded("jecharacters");
	public static boolean contains(String candidate, String query) {
		return JECH ? JEChMatch.contains(candidate, query) : candidate.contains(query);
	}
}
