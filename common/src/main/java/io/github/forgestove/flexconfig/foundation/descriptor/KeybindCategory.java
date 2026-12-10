package io.github.forgestove.flexconfig.foundation.descriptor;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;

import java.util.Map;
public record KeybindCategory(DescriptorGroup group, Map<String, ValueConfigNode> bindings) {}
