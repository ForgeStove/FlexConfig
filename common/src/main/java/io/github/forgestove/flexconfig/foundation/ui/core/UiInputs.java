package io.github.forgestove.flexconfig.foundation.ui.core;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
public class UiInputs {
	public static boolean shiftDown() {
		var window = ClientUtil.mc.getWindow().getWindow();
		return InputConstants.isKeyDown(window, InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(window, InputConstants.KEY_RSHIFT);
	}
	public static boolean controlDown() {
		var window = ClientUtil.mc.getWindow().getWindow();
		if (InputConstants.isKeyDown(window, InputConstants.KEY_LCONTROL)) return true;
		return InputConstants.isKeyDown(window, InputConstants.KEY_RCONTROL);
	}
}
