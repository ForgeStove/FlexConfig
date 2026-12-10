package io.github.forgestove.flexconfig.foundation.client;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import io.github.forgestove.flexconfig.api.CategoryIcon;
import io.github.forgestove.flexconfig.foundation.ClientEnvironment;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.schema.Group;
import io.github.forgestove.flexconfig.foundation.schema.KeybindCategory;
import io.github.forgestove.flexconfig.foundation.schema.Option;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.keybind.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.ui.factory.KeybindState;
import io.github.forgestove.flexconfig.foundation.ui.factory.KeybindSupport;
import io.github.forgestove.flexconfig.foundation.ui.model.RowRegistry;
import io.github.forgestove.flexconfig.foundation.ui.row.KeybindRow;
import net.minecraft.client.KeyMapping;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
public class MinecraftKeybinds implements KeybindSupport {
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
		var type = switch (keybind.type()) {
			case KEYSYM -> Type.KEYSYM;
			case SCANCODE -> Type.SCANCODE;
			case MOUSE -> Type.MOUSE;
		};
		return type.getOrCreate(keybind.code());
	}
	private static int activeModifiers() {
		var window = ClientUtil.mc.getWindow().getWindow();
		var flags = EntryKeybind.NONE;
		if (shiftDown(window)) flags |= EntryKeybind.SHIFT;
		if (controlDown(window)) flags |= EntryKeybind.CONTROL;
		if (altDown(window)) flags |= EntryKeybind.ALT;
		return flags;
	}
	private static boolean shiftDown(long window) {
		return InputConstants.isKeyDown(window, InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(window, InputConstants.KEY_RSHIFT);
	}
	private static boolean controlDown(long window) {
		return InputConstants.isKeyDown(window, InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(
			window,
			InputConstants.KEY_RCONTROL
		);
	}
	private static boolean altDown(long window) {
		return InputConstants.isKeyDown(window, InputConstants.KEY_LALT) || InputConstants.isKeyDown(window, InputConstants.KEY_RALT);
	}
	private static boolean isAnyModifierDown(long window) {
		return shiftDown(window) || controlDown(window) || altDown(window);
	}
	@Override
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
	@Override
	public @Nullable UiText displayValue(Object value) {
		if (!(value instanceof Key key)) return null;
		try {
			return UiText.nativeText(key.getDisplayName());
		} catch (RuntimeException ignored) {
			return UiText.translatable(key.getName());
		}
	}
	@Override
	public EntryKeybind fromRaw(Object key) {
		if (!(key instanceof Key raw)) return EntryKeybind.UNBOUND;
		var type = switch (raw.getType()) {
			case KEYSYM -> EntryKeybind.Type.KEYSYM;
			case SCANCODE -> EntryKeybind.Type.SCANCODE;
			case MOUSE -> EntryKeybind.Type.MOUSE;
		};
		return new EntryKeybind(type, raw.getValue(), EntryKeybind.NONE);
	}
	@Override
	public Object rawKey(EntryKeybind keybind) {
		return key(keybind);
	}
	@Override
	public Object unboundRawKey() {
		return InputConstants.UNKNOWN;
	}
	@Override
	public EntryKeybind captureKey(int keyCode) {
		return new EntryKeybind(EntryKeybind.Type.KEYSYM, keyCode, activeModifiers());
	}
	@Override
	public EntryKeybind captureMouse(int button) {
		return new EntryKeybind(EntryKeybind.Type.MOUSE, button, activeModifiers());
	}
	@Override
	public boolean isModifier(int keyCode) {
		return keyCode == InputConstants.KEY_LSHIFT
			|| keyCode == InputConstants.KEY_RSHIFT
			|| keyCode == InputConstants.KEY_LCONTROL
			|| keyCode == InputConstants.KEY_RCONTROL
			|| keyCode == InputConstants.KEY_LALT
			|| keyCode == InputConstants.KEY_RALT;
	}
	@Override
	public boolean isPressed(long window, EntryKeybind keybind) {
		if (keybind.isUnbound()) return false;
		var raw = key(keybind);
		var keyDown = switch (keybind.type()) {
			case KEYSYM, SCANCODE -> InputConstants.isKeyDown(window, raw.getValue());
			case MOUSE -> GLFW.glfwGetMouseButton(window, raw.getValue()) == GLFW.GLFW_PRESS;
		};
		if (!keyDown) return false;
		if (keybind.modifierFlags() == EntryKeybind.NONE) return !isAnyModifierDown(window);
		if ((keybind.modifierFlags() & EntryKeybind.SHIFT) != 0 && !shiftDown(window)) return false;
		if ((keybind.modifierFlags() & EntryKeybind.CONTROL) != 0 && !controlDown(window)) return false;
		return (keybind.modifierFlags() & EntryKeybind.ALT) == 0 || altDown(window);
	}
	@Override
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
	@Override
	public @Nullable KeybindCategory buildCategory(String modId) {
		var modMappings = new ArrayList<KeyMapping>();
		for (var mapping : ClientUtil.mc.options.keyMappings)
			if (mapping.getCategory().equals("key.categories." + modId)) modMappings.add(mapping);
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
	@Override
	public void saveOptions() {
		ClientUtil.mc.options.save();
	}
	@Override
	public boolean singleplayerServer() {
		return ClientUtil.mc.hasSingleplayerServer();
	}
}
