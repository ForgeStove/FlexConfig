package io.github.forgestove.flexconfig.foundation.tree;
public class CollectionElement {
	private Object value;
	private final Object baseline;
	CollectionElement(Object value, Object baseline) {
		this.value = value;
		this.baseline = baseline;
	}
	public Object value() {
		return value;
	}
	public Object baseline() {
		return baseline;
	}
	void setValue(Object value) {
		this.value = value;
	}
}
