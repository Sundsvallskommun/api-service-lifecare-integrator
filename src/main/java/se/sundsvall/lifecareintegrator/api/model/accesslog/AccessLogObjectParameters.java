package se.sundsvall.lifecareintegrator.api.model.accesslog;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.util.Objects;
import org.springdoc.core.annotations.ParameterObject;
import se.sundsvall.dept44.common.validators.annotation.OneOf;
import se.sundsvall.dept44.models.api.paging.AbstractParameterPagingBase;

@ParameterObject
@Schema(description = "Which Lifecare object to read the accesses of, and the page")
public class AccessLogObjectParameters extends AbstractParameterPagingBase {

	@Schema(description = "The care area the object was given out by", examples = "FAMILY_CARE", requiredMode = Schema.RequiredMode.REQUIRED)
	@OneOf({
		"FAMILY_CARE", "ELDERLY_CARE_SOL", "ELDERLY_CARE_LSS"
	})
	@NotBlank
	private String source;

	@Schema(description = "The kind of object", examples = "DECISION", requiredMode = Schema.RequiredMode.REQUIRED)
	@OneOf({
		"ACTUALISATION", "ATTACHMENT", "CALCULATION", "CONTACT", "DECISION", "DOCUMENT", "EXECUTION", "INVESTIGATION", "JOB_STIMULUS", "PAYEE", "PAYMENT", "PERSON", "REMINDER", "RESOURCE_ALLOCATION", "SERVICE"
	})
	@NotBlank
	private String type;

	@Schema(description = "The object's id in Lifecare, or the partyId for a person", examples = "12345", requiredMode = Schema.RequiredMode.REQUIRED)
	@NotBlank
	private String id;

	public static AccessLogObjectParameters create() {
		return new AccessLogObjectParameters();
	}

	public String getSource() {
		return source;
	}

	public void setSource(final String source) {
		this.source = source;
	}

	public AccessLogObjectParameters withSource(final String source) {
		this.source = source;
		return this;
	}

	public String getType() {
		return type;
	}

	public void setType(final String type) {
		this.type = type;
	}

	public AccessLogObjectParameters withType(final String type) {
		this.type = type;
		return this;
	}

	public String getId() {
		return id;
	}

	public void setId(final String id) {
		this.id = id;
	}

	public AccessLogObjectParameters withId(final String id) {
		this.id = id;
		return this;
	}

	public AccessLogObjectParameters withPage(final int page) {
		this.page = page;
		return this;
	}

	public AccessLogObjectParameters withLimit(final int limit) {
		this.limit = limit;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (!(o instanceof final AccessLogObjectParameters that)) {
			return false;
		}
		if (!super.equals(o)) {
			return false;
		}
		return Objects.equals(source, that.source) && Objects.equals(type, that.type) && Objects.equals(id, that.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(super.hashCode(), source, type, id);
	}

	@Override
	public String toString() {
		return "AccessLogObjectParameters{" +
			"source='" + source + '\'' +
			", type='" + type + '\'' +
			", id='" + id + '\'' +
			", page=" + page +
			", limit=" + limit +
			'}';
	}
}
