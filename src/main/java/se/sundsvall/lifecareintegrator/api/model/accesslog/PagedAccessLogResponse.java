package se.sundsvall.lifecareintegrator.api.model.accesslog;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import se.sundsvall.dept44.models.api.paging.PagingMetaData;

import static io.swagger.v3.oas.annotations.media.Schema.AccessMode.READ_ONLY;

@Schema(description = "A paged list of accesses to Lifecare objects, newest first")
public record PagedAccessLogResponse(

	@ArraySchema(schema = @Schema(description = "The accesses on this page")) List<AccessLogEntry> accessLogEntries,

	@JsonProperty("_meta") @Schema(implementation = PagingMetaData.class, accessMode = READ_ONLY) PagingMetaData metaData) {}
