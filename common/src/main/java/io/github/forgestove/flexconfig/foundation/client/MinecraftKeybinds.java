package io.github.forgestove.flexconfig.foundation.client;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import io.github.forgestove.flexconfig.api.CategoryIcon;
import io.github.forgestove.flexconfig.foundation.ClientEnvironment;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.keybind.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.keybind.KeybindPress;
import io.github.forgestove.flexconfig.foundation.schema.Group;
import io.github.forgestove.flexconfig.foundation.schema.KeybindCategory;
import io.github.forgestove.flexconfig.foundation.schema.Option;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.factory.KeybindState;
import io.github.forgestove.flexconfig.foundation.ui.model.RowRegistry;
import io.github.forgestove.flexconfig.foundation.ui.row.KeybindRow;
import net.minecraft.client.KeyMapping;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.system.MemoryStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
public class MinecraftKeybinds implements KeybindPress {
	public static final MinecraftKeybinds INSTANCE = new MinecraftKeybinds();
	static {
		ClientEnvironment.install(INSTANCE::singleplayerServer);
		RowRegistry.registerTypeProvider(
			(ctx, node, depth) -> {
				var row = new KeybindRow(ctx, node);
				row.setDepth(depth);
				row.stableKey(node);
				return List.of(row);
			},
			Key.class
		);
	}
	private static Key key(EntryKeybind keybind) {
		if (keybind.isUnbound()) return InputConstants.UNKNOWN;
		var type = keybind.type() == EntryKeybind.Type.MOUSE ? Type.MOUSE : Type.KEYBOARD;
		var code = keybind.type() == EntryKeybind.Type.MOUSE ? keybind.code() + 1 : keybind.code();
		return type.getOrCreate(code);
	}
	private static int activeModifiers() {
		var flags = EntryKeybind.NONE;
		if (shiftDown()) flags |= EntryKeybind.SHIFT;
		if (controlDown()) flags |= EntryKeybind.CONTROL;
		if (altDown()) flags |= EntryKeybind.ALT;
		return flags;
	}
	private static boolean shiftDown() {
		return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
	}
	private static boolean controlDown() {
		return InputConstants.isKeyDown(InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
	}
	private static boolean altDown() {
		return InputConstants.isKeyDown(InputConstants.KEY_LALT) || InputConstants.isKeyDown(InputConstants.KEY_RALT);
	}
	private static boolean isAnyModifierDown() {
		return shiftDown() || controlDown() || altDown();
	}
	private static boolean mouseDown(int button) {
		try (var stack = MemoryStack.stackPush()) {
			var state = SDLMouse.SDL_GetMouseState(stack.mallocFloat(1), stack.mallocFloat(1));
			return (state & 1 << button) != 0;
		}
	}
	public UiText displayName(EntryKeybind keybind) {
		var text = UiText.nativeText(key(keybind).getDisplayName());
		if (keybind.modifierFlags() != EntryKeybind.NONE) {
			var prefix = UiText.empty();
			if ((keybind.modifierFlags() & EntryKeybind.CONTROL) != 0) prefix = prefix.append("Ctrl+");
			if ((keybind.modifierFlags() & EntryKeybind.SHIFT) != 0) prefix = prefix.append("Shift+");
			if ((keybind.modifierFlags() & EntryKeybind.ALT) != 0) prefix = prefix.append("Alt+");
			text = prefix.append(text);
		}
		return text.withStyle(keybind.isUnbound() ? KeybindState.UNBOUND.color() : KeybindState.BOUND.color());
	}
	public @Nullable UiText displayValue(Object value) {
		if (!(value instanceof Key key)) return null;
		try {
			return UiText.nativeText(key.getDisplayName());
		} catch (RuntimeException ignored) {
			return UiText.translatable(key.getName());
		}
	}
	public EntryKeybind fromRaw(Object key) {
		if (!(key instanceof Key raw) || raw.equals(InputConstants.UNKNOWN)) return EntryKeybind.UNBOUND;
		if (raw.getType() == Type.MOUSE) return new EntryKeybind(EntryKeybind.Type.MOUSE, raw.getValue() - 1, EntryKeybind.NONE);
		return new EntryKeybind(EntryKeybind.Type.SCANCODE, raw.getValue(), EntryKeybind.NONE);
	}
	public Object rawKey(EntryKeybind keybind) {
		return key(keybind);
	}
	public Object unboundRawKey() {
		return InputConstants.UNKNOWN;
	}
	public EntryKeybind captureKey(int keyCode) {
		return new EntryKeybind(EntryKeybind.Type.SCANCODE, keyCode, activeModifiers());
	}
	public EntryKeybind captureMouse(int button) {
		return new EntryKeybind(EntryKeybind.Type.MOUSE, button, activeModifiers());
	}
	public boolean isModifier(int keyCode) {
		return keyCode == InputConstants.KEY_LSHIFT
			|| keyCode == InputConstants.KEY_RSHIFT
			|| keyCode == InputConstants.KEY_LCONTROL
			|| keyCode == InputConstants.KEY_RCONTROL
			|| keyCode == InputConstants.KEY_LALT
			|| keyCode == InputConstants.KEY_RALT;
	}
	@Override
	public boolean isPressed(EntryKeybind keybind) {
		if (keybind.isUnbound()) return false;
		var keyDown = keybind.type() == EntryKeybind.Type.MOUSE ? mouseDown(keybind.code()) : InputConstants.isKeyDown(keybind.code());
		if (!keyDown) return false;
		if (keybind.modifierFlags() == EntryKeybind.NONE) return !isAnyModifierDown();
		if ((keybind.modifierFlags() & EntryKeybind.SHIFT) != 0 && !shiftDown()) return false;
		if ((keybind.modifierFlags() & EntryKeybind.CONTROL) != 0 && !controlDown()) return false;
		return (keybind.modifierFlags() & EntryKeybind.ALT) == 0 || altDown();
	}
	public List<UiText> registeredUsages(EntryKeybind keybind) {
		var physical = keybind.physicalKey();
		var usages = new ArrayList<UiText>();
		for (var mapping : ClientUtil.mc.options.keyMappings) {
			var raw = ClientUtil.boundKey(mapping);
			if (raw.equals(InputConstants.UNKNOWN)) continue;
			if (!fromRaw(raw).physicalKey().equals(physical)) continue;
			usages.add(UiText.translatable(mapping.getName()));
		}
		return usages;
	}
	public @Nullable KeybindCategory buildCategory(String modId) {
		var modMappings = new ArrayList<KeyMapping>();
		for (var mapping : ClientUtil.mc.options.keyMappings)
			if (mapping.getCategory().id().getNamespace().equals(modId)) modMappings.add(mapping);
		if (modMappings.isEmpty()) return null;
		var group = new Group("keybinds", null, ConfigText.KEYBINDS_LABEL, null, CategoryIcon.NONE);
		var options = new LinkedHashMap<String, Option>();
		for (var i = 0; i < modMappings.size(); i++) {
			var mapping = modMappings.get(i);
			var path = "keybinds." + mapping.getName();
			var option = new Option(
				path,
				path,
				"keybinds",
				i,
				mapping.getName(),
				ConfigText.translatable(mapping.getName()),
				ConfigText.empty(),
				false,
				Key.class,
				null,
				null,
				null,
				null,
				null,
				null,
				null,
				mapping.getDefaultKey(),
				true,
				config -> ClientUtil.boundKey(mapping),
				(config, valueKey) -> mapping.setKey((Key) valueKey),
				null
			);
			options.put(path, option);
			group.addChild(path);
		}
		return new KeybindCategory(group, options);
	}
	public void saveOptions() {
		ClientUtil.mc.options.save();
	}
	public boolean singleplayerServer() {
		return ClientUtil.mc.hasSingleplayerServer();
	}
}
