package io.github.forgestove.flexconfig.foundation.schema;

import java.util.Map;
public record KeybindCategory(Group group, Map<String, Option> options) {}
