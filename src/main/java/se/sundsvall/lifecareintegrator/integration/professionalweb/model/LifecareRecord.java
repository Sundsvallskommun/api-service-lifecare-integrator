package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * A journal note or document as Lifecare hands it out, the blank one of a proposal or one read with its content, and as
 * Document/CreateJournalNote, CreateDocument, UpdateJournalNote and UpdateDocument take it back. The fields a blank
 * lacks, serviceId, time and locked, are sent only when the record carries them.
 *
 * @param documentId the record's id, 0 on a blank one
 * @param time       the record's time, which Lifecare carries beside occurenceTime
 * @param other      Lifecare's fields this model does not type, sent back unchanged because Lifecare's create and
 *                   update
 *                   overwrite the whole object
 */
public record LifecareRecord(
	Integer documentId,
	@JsonInclude(NON_NULL) Integer serviceId,
	String title,
	String content,
	Integer noteTypeCode,
	Integer documentTypeCode,
	String occurenceDate,
	String occurenceTime,
	@JsonInclude(NON_NULL) String time,
	@JsonProperty("protected") Boolean isProtected,
	@JsonInclude(NON_NULL) Boolean locked,
	String lockedSignature,
	String lockedDate,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
