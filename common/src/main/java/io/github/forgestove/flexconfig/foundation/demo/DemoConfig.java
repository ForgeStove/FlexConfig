package io.github.forgestove.flexconfig.foundation.demo;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import io.github.forgestove.flexconfig.FlexConfig;
import io.github.forgestove.flexconfig.api.CategoryIcon;
import io.github.forgestove.flexconfig.api.annotation.Category;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.api.annotation.Condition;
import io.github.forgestove.flexconfig.api.annotation.Config;
import io.github.forgestove.flexconfig.api.annotation.OnChange;
import io.github.forgestove.flexconfig.api.annotation.Range;
import io.github.forgestove.flexconfig.api.annotation.Regex;
import io.github.forgestove.flexconfig.api.annotation.RequiresRestart;
import io.github.forgestove.flexconfig.api.annotation.WarnCheat;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
@Config(FlexConfig.ID)
@SuppressWarnings("unused")
public class DemoConfig {
	@Category(CategoryIcon.GENERAL) public Appearance appearance = new Appearance();
	@Category(CategoryIcon.CONTROLS) public Behavior behavior = new Behavior();
	@Category(CategoryIcon.RESOURCE) public Collections collections = new Collections();
	@Category(CategoryIcon.EXPERIMENTAL) public Advanced advanced = new Advanced();
	public enum Theme {
		Default,
		Dark,
		Light
	}
	public enum Corner {
		TopLeft,
		TopRight,
		BottomLeft,
		BottomRight,
		Center
	}
	public static class Appearance {
		public Theme theme = Theme.Dark;
		@ColorValue public int accentColor = 0x3C8527;
		@ColorValue(true) public int overlayColor = 0x801E1E1F;
		@Range(value = "[0,100]", slider = true, step = 5) public int opacity = 100;
		@Range(value = "[0.5,2.0]", slider = true, step = 0.05) public double uiScale = 1.0;
		@Range(value = "[0,4]", slider = true) public float animationSpeed = 1f;
		public Point offset = new Point(0, 0);
		public boolean showTooltips = true;
	}
	public static class Behavior {
		public boolean enabled = true;
		@RequiresRestart public boolean heavyFeature = false;
		@OnChange(DemoChangeHandler.class) public boolean livePreview = true;
		@WarnCheat public boolean debugOverlay = false;
		@Condition(value = FlexConfig.ID) public boolean modGated = true;
		public Key toggleKey = InputConstants.UNKNOWN;
		public Character prefix = '#';
		@Category public Nested nested = new Nested();
		public static class Nested {
			public boolean deep = true;
			public int depth = 2;
		}
	}
	public static class Collections {
		@Range("[1,32]") @Regex("[a-z0-9_-]+") public String name = "flexconfig";
		public List<String> keywords = new ArrayList<>(List.of("flex", "ui"));
		public List<Theme> themeCycle = new ArrayList<>(List.of(Theme.Dark, Theme.Light));
		public int[] weights = {1, 2, 3};
		public String[] tags = {"flex", "config"};
		public List<List<Integer>> matrix = new ArrayList<>(List.of(new ArrayList<>(List.of(1, 2))));
		public List<Rule> rules = new ArrayList<>(List.of(new Rule("first", 1)));
		public static class Rule {
			public String name;
			public int value;
			@Category public Extra extra = new Extra();
			public Rule() {}
			public Rule(String name, int value) {
				this.name = name;
				this.value = value;
			}
			public static class Extra {
				public boolean enabled = true;
			}
		}
	}
	public static class Advanced {
		@Range("[0,10000000]") public long seed = 123456789L;
		@Range("{1,2,3,4,5}") public int precision = 2;
		@Range("[0,64]") public String description = "UI demo";
		public Corner corner = Corner.Center;
	}
}
