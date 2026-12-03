package se.sundsvall.lifecareintegrator.api.model.accesslog;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.Objects;

@Schema(description = "One access to a Lifecare object by a user in a calling system")
public class AccessLogEntry {

	@Schema(description = "When the access happened", examples = "2026-12-02T10:15:30.123+01:00")
	private OffsetDateTime created;

	@Schema(description = "What the call did to the object", examples = "READ")
	private String action;

	@Schema(description = "The care area the object was given out by", examples = "FAMILY_CARE")
	private String source;

	@Schema(description = "The kind of object", examples = "DECISION")
	private String objectType;

	@Schema(description = "The object's id in Lifecare, or the partyId for a person", examples = "12345")
	private String objectId;

	@Schema(description = "Party id of the person the data is about, when the call named them", examples = "81471222-5798-11e9-ae24-57fa13b361e1")
	private String partyId;

	@Schema(description = "Id of the service the object belongs to, when known", examples = "42")
	private String serviceId;

	@Schema(description = "What a read of a service or a person showed, when it was not the object itself", examples = "DECISION_PROPOSAL")
	private String view;

	@Schema(description = "The calling system", examples = "caremanagement")
	private String clientId;

	@Schema(description = "The user in the calling system", examples = "joe01doe")
	private String user;

	@Schema(description = "The type of the user", examples = "adAccount")
	private String userType;

	@Schema(description = "The calling system's own reference, such as an errand id. Left out when reading by object", examples = "ERRAND-42")
	private String reference;

	public static AccessLogEntry create() {
		return new AccessLogEntry();
	}

	public OffsetDateTime getCreated() {
		return created;
	}

	public void setCreated(final OffsetDateTime created) {
		this.created = created;
	}

	public AccessLogEntry withCreated(final OffsetDateTime created) {
		this.created = created;
		return this;
	}

	public String getAction() {
		return action;
	}

	public void setAction(final String action) {
		this.action = action;
	}

	public AccessLogEntry withAction(final String action) {
		this.action = action;
		return this;
	}

	public String getSource() {
		return source;
	}

	public void setSource(final String source) {
		this.source = source;
	}

	public AccessLogEntry withSource(final String source) {
		this.source = source;
		return this;
	}

	public String getObjectType() {
		return objectType;
	}

	public void setObjectType(final String objectType) {
		this.objectType = objectType;
	}

	public AccessLogEntry withObjectType(final String objectType) {
		this.objectType = objectType;
		return this;
	}

	public String getObjectId() {
		return objectId;
	}

	public void setObjectId(final String objectId) {
		this.objectId = objectId;
	}

	public AccessLogEntry withObjectId(final String objectId) {
		this.objectId = objectId;
		return this;
	}

	public String getPartyId() {
		return partyId;
	}

	public void setPartyId(final String partyId) {
		this.partyId = partyId;
	}

	public AccessLogEntry withPartyId(final String partyId) {
		this.partyId = partyId;
		return this;
	}

	public String getServiceId() {
		return serviceId;
	}

	public void setServiceId(final String serviceId) {
		this.serviceId = serviceId;
	}

	public AccessLogEntry withServiceId(final String serviceId) {
		this.serviceId = serviceId;
		return this;
	}

	public String getView() {
		return view;
	}

	public void setView(final String view) {
		this.view = view;
	}

	public AccessLogEntry withView(final String view) {
		this.view = view;
		return this;
	}

	public String getClientId() {
		return clientId;
	}

	public void setClientId(final String clientId) {
		this.clientId = clientId;
	}

	public AccessLogEntry withClientId(final String clientId) {
		this.clientId = clientId;
		return this;
	}

	public String getUser() {
		return user;
	}

	public void setUser(final String user) {
		this.user = user;
	}

	public AccessLogEntry withUser(final String user) {
		this.user = user;
		return this;
	}

	public String getUserType() {
		return userType;
	}

	public void setUserType(final String userType) {
		this.userType = userType;
	}

	public AccessLogEntry withUserType(final String userType) {
		this.userType = userType;
		return this;
	}

	public String getReference() {
		return reference;
	}

	public void setReference(final String reference) {
		this.reference = reference;
	}

	public AccessLogEntry withReference(final String reference) {
		this.reference = reference;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final AccessLogEntry that = (AccessLogEntry) o;
		return Objects.equals(created, that.created) && Objects.equals(action, that.action) && Objects.equals(source, that.source) && Objects.equals(objectType, that.objectType) && Objects.equals(objectId, that.objectId) && Objects.equals(partyId,
			that.partyId) && Objects.equals(serviceId, that.serviceId) && Objects.equals(view, that.view) && Objects.equals(clientId, that.clientId) && Objects.equals(user, that.user) && Objects.equals(userType, that.userType) && Objects.equals(reference,
				that.reference);
	}

	@Override
	public int hashCode() {
		return Objects.hash(created, action, source, objectType, objectId, partyId, serviceId, view, clientId, user, userType, reference);
	}

	@Override
	public String toString() {
		return "AccessLogEntry{" +
			"created=" + created +
			", action='" + action + '\'' +
			", source='" + source + '\'' +
			", objectType='" + objectType + '\'' +
			", objectId='" + objectId + '\'' +
			", partyId='" + partyId + '\'' +
			", serviceId='" + serviceId + '\'' +
			", view='" + view + '\'' +
			", clientId='" + clientId + '\'' +
			", user='" + user + '\'' +
			", userType='" + userType + '\'' +
			", reference='" + reference + '\'' +
			'}';
	}
}
