package se.sundsvall.lifecareintegrator.api.model.accesslog;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springdoc.core.annotations.ParameterObject;
import se.sundsvall.dept44.models.api.paging.AbstractParameterPagingBase;

@ParameterObject
@Schema(description = "Paging of an access log read")
public class AccessLogPagingParameters extends AbstractParameterPagingBase {

	public static AccessLogPagingParameters create() {
		return new AccessLogPagingParameters();
	}

	public AccessLogPagingParameters withPage(final int page) {
		this.page = page;
		return this;
	}

	public AccessLogPagingParameters withLimit(final int limit) {
		this.limit = limit;
		return this;
	}
}
