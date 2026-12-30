package se.sundsvall.lifecareintegrator.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CallingSystemTest {

	@AfterEach
	void resetRequest() {
		RequestContextHolder.resetRequestAttributes();
	}

	@Test
	void getAnswersTheCallingSystemSetForTheRequest() {
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));

		CallingSystem.set("caremanagement");

		assertThat(CallingSystem.get()).isEqualTo("caremanagement");
	}

	@Test
	void getWithoutCallingSystemIsNull() {
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));

		assertThat(CallingSystem.get()).isNull();
	}

	@Test
	void getOutsideARequestThrows() {
		assertThatThrownBy(CallingSystem::get).isInstanceOf(IllegalStateException.class);
	}
}
