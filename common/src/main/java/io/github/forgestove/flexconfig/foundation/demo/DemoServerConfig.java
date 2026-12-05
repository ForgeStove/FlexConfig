package io.github.forgestove.flexconfig.foundation.demo;
import io.github.forgestove.flexconfig.FlexConfig;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.annotation.Category;
import io.github.forgestove.flexconfig.api.annotation.Condition;
import io.github.forgestove.flexconfig.api.annotation.Config;
import io.github.forgestove.flexconfig.api.annotation.DoubleRange;
import io.github.forgestove.flexconfig.api.annotation.IntRange;
import io.github.forgestove.flexconfig.api.annotation.LongRange;
import io.github.forgestove.flexconfig.api.annotation.RequiresRestart;
import io.github.forgestove.flexconfig.api.annotation.StringLength;
import io.github.forgestove.flexconfig.api.annotation.WarnCheat;

import java.util.ArrayList;
import java.util.List;
@Config(value = FlexConfig.ID, type = ConfigType.SERVER)
@SuppressWarnings("unused") // 配置字段全部由反射读取
public class DemoServerConfig {
	@Category public Gameplay gameplay = new Gameplay();
	@Category public Limits limits = new Limits();
	public static class Gameplay {
		@IntRange(min = 1, max = 64, slider = true) public int maxPlayersPerTeam = 8;
		public boolean friendlyFire = true;
		@RequiresRestart(RestartType.WORLD) public boolean hardcore = false;
		public List<String> whitelist = new ArrayList<>(List.of("Steve", "Alex"));
		@StringLength(min = 1, max = 32) public String motd = "Flex Config demo";
	}
	public static class Limits {
		@IntRange(min = 1, max = 1000) public int maxEntitiesPerChunk = 128;
		@LongRange(min = 0) public long worldSeed = 0L;
		@DoubleRange(min = 0.0, max = 100.0, slider = true) public double mobSpawnRate = 1.0;
		@WarnCheat public boolean allowCheats = false;
		@Condition(value = FlexConfig.ID) public boolean visibleWithMod = true;
	}
}
