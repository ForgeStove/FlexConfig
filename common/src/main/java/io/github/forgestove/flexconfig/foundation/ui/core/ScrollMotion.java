package io.github.forgestove.flexconfig.foundation.ui.core;
public interface ScrollMotion {
	double value();
	double target();
	void setTarget(double value);
	void snap(double value);
	void update(float seconds);
}
