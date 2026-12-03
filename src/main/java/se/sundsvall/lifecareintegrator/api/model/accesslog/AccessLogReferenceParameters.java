package se.sundsvall.lifecareintegrator.api.model.accesslog;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.util.Objects;
import org.springdoc.core.annotations.ParameterObject;
import se.sundsvall.dept44.models.api.paging.AbstractParameterPagingBase;

@ParameterObject
@Schema(description = "Which reference to read the accesses of, and the page")
public class AccessLogReferenceParameters extends AbstractParameterPagingBase {

	@Schema(description = "The reference the calling system sent in X-Reference", examples = "ERRAND-42", requiredMode = Schema.RequiredMode.REQUIRED)
	@NotBlank
	private String reference;

	public static AccessLogReferenceParameters create() {
		return new AccessLogReferenceParameters();
	}

	public String getReference() {
		return reference;
	}

	public void setReference(final String reference) {
		this.reference = reference;
	}

	public AccessLogReferenceParameters withReference(final String reference) {
		this.reference = reference;
		return this;
	}

	public AccessLogReferenceParameters withPage(final int page) {
		this.page = page;
		return this;
	}

	public AccessLogReferenceParameters withLimit(final int limit) {
		this.limit = limit;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (!(o instanceof final AccessLogReferenceParameters that)) {
			return false;
		}
		if (!super.equals(o)) {
			return false;
		}
		return Objects.equals(reference, that.reference);
	}

	@Override
	public int hashCode() {
		return Objects.hash(super.hashCode(), reference);
	}

	@Override
	public String toString() {
		return "AccessLogReferenceParameters{" +
			"reference='" + reference + '\'' +
			", page=" + page +
			", limit=" + limit +
			'}';
	}
}
