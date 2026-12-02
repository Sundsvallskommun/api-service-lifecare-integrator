package se.sundsvall.lifecareintegrator.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CallerTest {

	@AfterEach
	void resetRequest() {
		RequestContextHolder.resetRequestAttributes();
	}

	@Test
	void currentReturnsTheCallerSetForTheRequest() {
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
		final var caller = new Caller("caremanagement", "joe01doe", "adAccount", "ERRAND-42");

		caller.setForCurrentRequest();

		assertThat(Caller.current()).isSameAs(caller);
	}

	@Test
	void currentWithoutCallerThrows() {
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));

		assertThatThrownBy(Caller::current).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void currentOutsideARequestThrows() {
		assertThatThrownBy(Caller::current).isInstanceOf(IllegalStateException.class);
	}
}
