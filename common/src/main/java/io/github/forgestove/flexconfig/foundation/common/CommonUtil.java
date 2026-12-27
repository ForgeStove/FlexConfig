package io.github.forgestove.flexconfig.foundation.common;
import io.github.forgestove.flexconfig.FlexConfig;
import net.minecraft.resources.Identifier;
public class CommonUtil {
	public static Identifier getFlexRes(String path) {
		return Identifier.fromNamespaceAndPath(FlexConfig.ID, path);
	}
}
