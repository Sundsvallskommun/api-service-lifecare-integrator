package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A Lifecare object that is sent back to Lifecare. Lifecare's create and update overwrite the whole object, so the
 * fields the subclass does not type are kept as Lifecare sent them and written back with it.
 */
public abstract class LifecareObject {

	private final Map<String, Object> otherFields = new LinkedHashMap<>();

	@JsonAnyGetter
	public Map<String, Object> getOtherFields() {
		return otherFields;
	}

	@JsonAnySetter
	public void putOtherField(final String name, final Object value) {
		otherFields.put(name, value);
	}

	public void removeOtherField(final String name) {
		otherFields.remove(name);
	}
}
