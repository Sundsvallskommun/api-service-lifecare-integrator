package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Objects;

@Schema(description = "A reminder (bevakning) on a service in Lifecare")
public class Reminder {

	@Schema(description = "The reminder's id in Lifecare", examples = "40")
	private Integer id;

	@Schema(description = "The reminder date. Left out when Lifecare gives none", examples = "2026-09-23")
	private LocalDate date;

	@Schema(description = "The status's text, empty when Lifecare gives none", examples = "Ej påbörjad")
	private String status;

	@Schema(description = "The status's code", examples = "3")
	private Integer statusCode;

	@Schema(description = "The priority's text, empty when Lifecare gives none", examples = "Normal")
	private String priority;

	@Schema(description = "The priority's code", examples = "2")
	private Integer priorityCode;

	@Schema(description = "The reminder type's text, empty when Lifecare gives none", examples = "Manuell bevakning insats")
	private String type;

	@Schema(description = "What the reminder is on, empty when Lifecare gives none", examples = "IFO.Insats")
	private String objectType;

	@Schema(description = "The reminder's text, empty when Lifecare gives none", examples = "Kontrollera hyran")
	private String text;

	@Schema(description = "The name of the caseworker the reminder is for, their id when Lifecare gives no name", examples = "Test Handläggare")
	private String caseworker;

	@Schema(description = "The id of the caseworker the reminder is for, empty when Lifecare gives none", examples = "TEST")
	private String caseworkerId;

	public static Reminder create() {
		return new Reminder();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public Reminder withId(final Integer id) {
		this.id = id;
		return this;
	}

	public LocalDate getDate() {
		return date;
	}

	public void setDate(final LocalDate date) {
		this.date = date;
	}

	public Reminder withDate(final LocalDate date) {
		this.date = date;
		return this;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(final String status) {
		this.status = status;
	}

	public Reminder withStatus(final String status) {
		this.status = status;
		return this;
	}

	public Integer getStatusCode() {
		return statusCode;
	}

	public void setStatusCode(final Integer statusCode) {
		this.statusCode = statusCode;
	}

	public Reminder withStatusCode(final Integer statusCode) {
		this.statusCode = statusCode;
		return this;
	}

	public String getPriority() {
		return priority;
	}

	public void setPriority(final String priority) {
		this.priority = priority;
	}

	public Reminder withPriority(final String priority) {
		this.priority = priority;
		return this;
	}

	public Integer getPriorityCode() {
		return priorityCode;
	}

	public void setPriorityCode(final Integer priorityCode) {
		this.priorityCode = priorityCode;
	}

	public Reminder withPriorityCode(final Integer priorityCode) {
		this.priorityCode = priorityCode;
		return this;
	}

	public String getType() {
		return type;
	}

	public void setType(final String type) {
		this.type = type;
	}

	public Reminder withType(final String type) {
		this.type = type;
		return this;
	}

	public String getObjectType() {
		return objectType;
	}

	public void setObjectType(final String objectType) {
		this.objectType = objectType;
	}

	public Reminder withObjectType(final String objectType) {
		this.objectType = objectType;
		return this;
	}

	public String getText() {
		return text;
	}

	public void setText(final String text) {
		this.text = text;
	}

	public Reminder withText(final String text) {
		this.text = text;
		return this;
	}

	public String getCaseworker() {
		return caseworker;
	}

	public void setCaseworker(final String caseworker) {
		this.caseworker = caseworker;
	}

	public Reminder withCaseworker(final String caseworker) {
		this.caseworker = caseworker;
		return this;
	}

	public String getCaseworkerId() {
		return caseworkerId;
	}

	public void setCaseworkerId(final String caseworkerId) {
		this.caseworkerId = caseworkerId;
	}

	public Reminder withCaseworkerId(final String caseworkerId) {
		this.caseworkerId = caseworkerId;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final Reminder that = (Reminder) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(date, that.date)
			&& Objects.equals(status, that.status)
			&& Objects.equals(statusCode, that.statusCode)
			&& Objects.equals(priority, that.priority)
			&& Objects.equals(priorityCode, that.priorityCode)
			&& Objects.equals(type, that.type)
			&& Objects.equals(objectType, that.objectType)
			&& Objects.equals(text, that.text)
			&& Objects.equals(caseworker, that.caseworker)
			&& Objects.equals(caseworkerId, that.caseworkerId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, date, status, statusCode, priority, priorityCode, type, objectType, text, caseworker, caseworkerId);
	}

	@Override
	public String toString() {
		return "Reminder{" +
			"id=" + id +
			", date=" + date +
			", status='" + status + '\'' +
			", statusCode=" + statusCode +
			", priority='" + priority + '\'' +
			", priorityCode=" + priorityCode +
			", type='" + type + '\'' +
			", objectType='" + objectType + '\'' +
			", text='" + text + '\'' +
			", caseworker='" + caseworker + '\'' +
			", caseworkerId='" + caseworkerId + '\'' +
			'}';
	}
}
