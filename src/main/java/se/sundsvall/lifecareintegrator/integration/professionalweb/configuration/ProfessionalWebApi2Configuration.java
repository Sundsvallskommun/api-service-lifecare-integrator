package se.sundsvall.lifecareintegrator.integration.professionalweb.configuration;

import feign.Client;
import feign.Logger;
import feign.Request;
import feign.optionals.OptionalDecoder;
import org.springframework.cloud.openfeign.FeignBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import se.sundsvall.dept44.configuration.feign.FeignConfiguration;
import se.sundsvall.dept44.configuration.feign.FeignMultiCustomizer;
import se.sundsvall.dept44.security.Truststore;
import se.sundsvall.lifecareintegrator.integration.LifecareOkHttpClientFactory;
import se.sundsvall.lifecareintegrator.integration.professionalweb.session.ProfessionalWebSession;
import tools.jackson.databind.json.JsonMapper;

import static java.util.concurrent.TimeUnit.SECONDS;
import static tools.jackson.core.StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN;
import static tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;
import static tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS;
import static tools.jackson.databind.MapperFeature.SORT_CREATOR_PROPERTIES_FIRST;

@Import(FeignConfiguration.class)
public class ProfessionalWebApi2Configuration {

	public static final String CLIENT_ID = "lifecare-professionalweb";

	@Bean
	Client okHttpClient(final Truststore truststore) {
		return new ProfessionalWebHtmlBufferingClient(new ProfessionalWebEmptyQueryValueClient(LifecareOkHttpClientFactory.createHttp11Client(truststore)));
	}

	@Bean
	FeignBuilderCustomizer feignBuilderCustomizer(final ProfessionalWebProperties properties, final ProfessionalWebSession session) {
		final var json = createJsonMapper();
		return FeignMultiCustomizer.create()
			.withErrorDecoder(new ProfessionalWebErrorDecoder())
			.withRequestInterceptor(new ProfessionalWebSessionInterceptor(properties, session))
			// Redirects are read, not followed: one to the identity portal means the session is gone
			.withRequestOptions(new Request.Options(properties.connectTimeout(), SECONDS, properties.readTimeout(), SECONDS, false))
			.withCustomizer(builder -> builder
				.logLevel(Logger.Level.NONE)
				.encoder(new ProfessionalWebEncoder(json))
				.decoder(new OptionalDecoder(new ProfessionalWebDecoder(json)))
				.responseInterceptor(new ProfessionalWebSessionResponseInterceptor(session))
				.retryer(new ProfessionalWebSessionRetryer(session)))
			.composeCustomizersToOne();
	}

	/**
	 * Lifecare's JSON for the typed models. A decimal keeps Lifecare's spelling, also in a field no model types, and is
	 * written without exponent, as Lifecare's web app writes it. A model writes its fields in alphabetical order, not in
	 * the order of its record components.
	 */
	public static JsonMapper createJsonMapper() {
		return JsonMapper.builder()
			.disable(FAIL_ON_UNKNOWN_PROPERTIES)
			.enable(USE_BIG_DECIMAL_FOR_FLOATS)
			.enable(WRITE_BIGDECIMAL_AS_PLAIN)
			.disable(SORT_CREATOR_PROPERTIES_FIRST)
			.build();
	}
}
