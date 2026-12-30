package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * An income, expense or special expense type a normberäkning may have.
 *
 * @param isJobStimulus      whether jobbstimulans applies to the income type
 * @param jobStimulusPercent the percent jobbstimulans takes off the income
 */
public record LifecareCalculationType(
	Integer id,
	String text,
	@JsonProperty("isActive") Boolean isActive,
	@JsonProperty("isJobStimulus") Boolean isJobStimulus,
	BigDecimal jobStimulusPercent) {
}
