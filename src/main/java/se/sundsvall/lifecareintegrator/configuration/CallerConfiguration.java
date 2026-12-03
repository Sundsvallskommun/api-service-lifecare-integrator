package se.sundsvall.lifecareintegrator.configuration;

import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.CallerInterceptor;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static se.sundsvall.lifecareintegrator.api.CallerInterceptor.MISSING_CLIENT;
import static se.sundsvall.lifecareintegrator.api.CallerInterceptor.MISSING_USER;
import static se.sundsvall.lifecareintegrator.api.CallerInterceptor.REFERENCE_HEADER;
import static se.sundsvall.lifecareintegrator.api.CallerInterceptor.REFERENCE_MAX_LENGTH;
import static se.sundsvall.lifecareintegrator.api.CallerInterceptor.USER_MAX_LENGTH;
import static se.sundsvall.lifecareintegrator.api.CallerInterceptor.USER_TYPE_MAX_LENGTH;

@Configuration
public class CallerConfiguration implements WebMvcConfigurer {

	private static final String PROBLEM_SCHEMA = "#/components/schemas/Problem";

	private final JsonMapper jsonMapper;

	public CallerConfiguration(final JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public void addInterceptors(final InterceptorRegistry registry) {
		registry.addInterceptor(new CallerInterceptor(jsonMapper));
	}

	@Bean
	OperationCustomizer callerOperationCustomizer() {
		return (operation, handler) -> {
			if (CallerInterceptor.isOwnResource(handler)) {
				operation.addParametersItem(new HeaderParameter()
					.name(Identifier.HEADER_NAME)
					.description("The user in the client system, at most " + USER_MAX_LENGTH + " characters with a type of at most " + USER_TYPE_MAX_LENGTH)
					.required(true)
					.example("joe01doe; type=adAccount")
					.schema(new StringSchema()));
				operation.addParametersItem(new HeaderParameter()
					.name(REFERENCE_HEADER)
					.description("The client's own reference for the call, such as an errand id, stored with every access it logs")
					.required(false)
					.example("ERRAND-42")
					.schema(new StringSchema().maxLength(REFERENCE_MAX_LENGTH)));
				operation.getResponses().addApiResponse("401", toProblemResponse(MISSING_CLIENT));
				operation.getResponses().putIfAbsent("400", toProblemResponse(MISSING_USER));
			}
			return operation;
		};
	}

	private static ApiResponse toProblemResponse(final String description) {
		return new ApiResponse()
			.description(description)
			.content(new Content().addMediaType(APPLICATION_PROBLEM_JSON_VALUE, new MediaType().schema(new Schema<>().$ref(PROBLEM_SCHEMA))));
	}
}
