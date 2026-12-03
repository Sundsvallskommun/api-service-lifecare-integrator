package se.sundsvall.lifecareintegrator.api.model.accesslog;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.util.Objects;
import org.springdoc.core.annotations.ParameterObject;
import se.sundsvall.dept44.models.api.paging.AbstractParameterPagingBase;

@ParameterObject
@Schema(description = "Which user to read the accesses of, and the page")
public class AccessLogUserParameters extends AbstractParameterPagingBase {

	@Schema(description = "The user as sent in X-Sent-By, without the type. Matched regardless of case and type", examples = "joe01doe", requiredMode = Schema.RequiredMode.REQUIRED)
	@NotBlank
	private String user;

	public static AccessLogUserParameters create() {
		return new AccessLogUserParameters();
	}

	public String getUser() {
		return user;
	}

	public void setUser(final String user) {
		this.user = user;
	}

	public AccessLogUserParameters withUser(final String user) {
		this.user = user;
		return this;
	}

	public AccessLogUserParameters withPage(final int page) {
		this.page = page;
		return this;
	}

	public AccessLogUserParameters withLimit(final int limit) {
		this.limit = limit;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (!(o instanceof final AccessLogUserParameters that)) {
			return false;
		}
		if (!super.equals(o)) {
			return false;
		}
		return Objects.equals(user, that.user);
	}

	@Override
	public int hashCode() {
		return Objects.hash(super.hashCode(), user);
	}

	@Override
	public String toString() {
		return "AccessLogUserParameters{" +
			"user='" + user + '\'' +
			", page=" + page +
			", limit=" + limit +
			'}';
	}
}
