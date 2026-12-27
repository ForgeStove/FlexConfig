package io.github.forgestove.flexconfig.foundation.ui.core;
import com.mojang.blaze3d.platform.InputConstants;
public class UiInputs {
	public static boolean shiftDown() {
		return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
	}
	public static boolean controlDown() {
		if (InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)) return true;
		return InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
	}
}
