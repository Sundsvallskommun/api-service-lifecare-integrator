package se.sundsvall.lifecareintegrator.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import se.sundsvall.lifecareintegrator.api.CallerInterceptor;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class CallerConfiguration implements WebMvcConfigurer {

	private final JsonMapper jsonMapper;

	public CallerConfiguration(final JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public void addInterceptors(final InterceptorRegistry registry) {
		registry.addInterceptor(new CallerInterceptor(jsonMapper));
	}

}
