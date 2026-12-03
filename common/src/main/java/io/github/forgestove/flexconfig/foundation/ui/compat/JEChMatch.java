package io.github.forgestove.flexconfig.foundation.ui.compat;
import me.towdium.jecharacters.utils.Match;
public class JEChMatch {
	public static boolean contains(String candidate, String query) {
		return Match.contains(candidate, query);
	}
}
