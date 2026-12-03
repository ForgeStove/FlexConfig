package io.github.forgestove.flexconfig.api.annotation;
import io.github.forgestove.flexconfig.api.CategoryIcon;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Category {
	/** 侧边栏图标，默认不显示。 */
	CategoryIcon icon() default CategoryIcon.NONE;
}
