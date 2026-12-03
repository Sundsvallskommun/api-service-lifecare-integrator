package se.sundsvall.lifecareintegrator.integration.familycare.configuration;

import feign.Client;
import feign.Feign;
import feign.Logger;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.cloud.openfeign.FeignBuilderCustomizer;
import se.sundsvall.dept44.configuration.feign.FeignMultiCustomizer;
import se.sundsvall.dept44.configuration.feign.decoder.ProblemErrorDecoder;
import se.sundsvall.dept44.security.Truststore;
import se.sundsvall.lifecareintegrator.integration.LifecareOkHttpClientFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static se.sundsvall.lifecareintegrator.integration.familycare.configuration.FamilyCareConfiguration.CLIENT_ID;

@ExtendWith(MockitoExtension.class)
class FamilyCareConfigurationTest {

	@Spy
	private FeignMultiCustomizer feignMultiCustomizerSpy;

	@Mock
	private FeignBuilderCustomizer feignBuilderCustomizerMock;

	@Mock
	private Truststore truststoreMock;

	@Mock
	private Client clientMock;

	@Mock
	private FamilyCareProperties propertiesMock;

	@Test
	void testFeignBuilderCustomizer() {
		final var configuration = new FamilyCareConfiguration();

		when(propertiesMock.domain()).thenReturn("the-domain");
		when(propertiesMock.key()).thenReturn("the-key");
		when(propertiesMock.connectTimeout()).thenReturn(1);
		when(propertiesMock.readTimeout()).thenReturn(2);
		when(feignMultiCustomizerSpy.composeCustomizersToOne()).thenReturn(feignBuilderCustomizerMock);

		try (final MockedStatic<FeignMultiCustomizer> feignMultiCustomizerMock = Mockito.mockStatic(FeignMultiCustomizer.class)) {
			feignMultiCustomizerMock.when(FeignMultiCustomizer::create).thenReturn(feignMultiCustomizerSpy);

			final var customizer = configuration.feignBuilderCustomizer(propertiesMock);

			final ArgumentCaptor<ProblemErrorDecoder> errorDecoderCaptor = ArgumentCaptor.forClass(ProblemErrorDecoder.class);
			final ArgumentCaptor<RequestInterceptor> interceptorCaptor = ArgumentCaptor.forClass(RequestInterceptor.class);

			verify(feignMultiCustomizerSpy).withErrorDecoder(errorDecoderCaptor.capture());
			verify(feignMultiCustomizerSpy).withRequestInterceptor(interceptorCaptor.capture());
			verify(feignMultiCustomizerSpy).withRequestTimeoutsInSeconds(1, 2);
			verify(feignMultiCustomizerSpy).composeCustomizersToOne();

			assertThat(errorDecoderCaptor.getValue()).hasFieldOrPropertyWithValue("integrationName", CLIENT_ID);
			assertThat(customizer).isSameAs(feignBuilderCustomizerMock);

			final var template = new RequestTemplate();
			interceptorCaptor.getValue().apply(template);

			assertThat(template.queries().get("domain")).containsExactly("the-domain");
			assertThat(template.queries().get("key")).containsExactly("the-key");
			// The key travels in the query string only: a second carrier makes EC reject the request as ambiguous.
			assertThat(template.headers()).doesNotContainKey("X-API-Key");
		}
	}

	@Test
	void testKeyForPicksTheUserKeyForTheUsersDirectory() {
		when(propertiesMock.getUserKeyOrDefault()).thenReturn("the-user-key");

		assertThat(FamilyCareConfiguration.selectKey("/apifc/v1/Users/GetUsers", propertiesMock)).isEqualTo("the-user-key");
	}

	@Test
	void testKeyForPicksTheMainKeyForEverythingElse() {
		when(propertiesMock.key()).thenReturn("the-key");

		assertThat(FamilyCareConfiguration.selectKey("/apifc/v1/Persons", propertiesMock)).isEqualTo("the-key");
		assertThat(FamilyCareConfiguration.selectKey(null, propertiesMock)).isEqualTo("the-key");
	}

	@Test
	void testOkHttpClientIsPinnedToHttp11() {
		final var configuration = new FamilyCareConfiguration();

		try (final MockedStatic<LifecareOkHttpClientFactory> factoryMock = Mockito.mockStatic(LifecareOkHttpClientFactory.class)) {
			factoryMock.when(() -> LifecareOkHttpClientFactory.createHttp11Client(truststoreMock)).thenReturn(clientMock);

			assertThat(configuration.okHttpClient(truststoreMock)).isSameAs(clientMock);
		}
	}

	/** dept44 sets Feign to FULL, which would log the personnummer and the key in every request URL. */
	@Test
	void testFeignLogsNothingByDefault() {
		final var properties = new Binder(new MapConfigurationPropertySource(Map.of(
			"integration.familycare.url", "http://fc",
			"integration.familycare.domain", "the-domain",
			"integration.familycare.key", "the-key")))
			.bind("integration.familycare", FamilyCareProperties.class).get();
		final var builder = mock(Feign.Builder.class, RETURNS_SELF);

		new FamilyCareConfiguration().feignBuilderCustomizer(properties).customize(builder);

		verify(builder).logLevel(Logger.Level.NONE);
	}
}
