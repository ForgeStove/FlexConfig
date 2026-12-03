package io.github.forgestove.flexconfig.api.annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ColorValue {
	/** {@code true} 为 ARGB，{@code false} 为 RGB。 */
	boolean value() default false;
}
