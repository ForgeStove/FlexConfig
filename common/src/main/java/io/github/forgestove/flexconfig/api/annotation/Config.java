package io.github.forgestove.flexconfig.api.annotation;
import io.github.forgestove.flexconfig.api.ConfigType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Config {
	String value();
	ConfigType type() default ConfigType.CLIENT;
}
