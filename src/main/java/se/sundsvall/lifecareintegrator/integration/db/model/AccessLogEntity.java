package se.sundsvall.lifecareintegrator.integration.db.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.Objects;
import org.hibernate.annotations.TimeZoneStorage;

import static jakarta.persistence.EnumType.STRING;
import static java.time.temporal.ChronoUnit.MICROS;
import static org.hibernate.annotations.TimeZoneStorageType.NORMALIZE;

@Entity
@Table(name = "access_log")
public class AccessLogEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, length = 255)
	private String id;

	@TimeZoneStorage(NORMALIZE)
	@Column(name = "created", nullable = false)
	private OffsetDateTime created;

	@Column(name = "municipality_id", nullable = false, length = 8)
	private String municipalityId;

	@Enumerated(STRING)
	@Column(name = "action", nullable = false, length = 16)
	private AccessAction action;

	@Enumerated(STRING)
	@Column(name = "source", nullable = false, length = 32)
	private AccessSource source;

	@Enumerated(STRING)
	@Column(name = "object_type", nullable = false, length = 32)
	private AccessObjectType objectType;

	@Column(name = "object_id", nullable = false, length = 255)
	private String objectId;

	@Column(name = "party_id", length = 36)
	private String partyId;

	@Column(name = "service_id", length = 64)
	private String serviceId;

	@Enumerated(STRING)
	@Column(name = "view", length = 32)
	private AccessView view;

	@Column(name = "client_id", nullable = false, length = 255)
	private String clientId;

	@Column(name = "sent_by", nullable = false, length = 255)
	private String sentBy;

	@Column(name = "sent_by_type", nullable = false, length = 64)
	private String sentByType;

	@Column(name = "reference", length = 255)
	private String reference;

	public static AccessLogEntity create() {
		return new AccessLogEntity();
	}

	@PrePersist
	void onCreate() {
		created = OffsetDateTime.now().truncatedTo(MICROS);
	}

	public String getId() {
		return id;
	}

	public void setId(final String id) {
		this.id = id;
	}

	public AccessLogEntity withId(final String id) {
		this.id = id;
		return this;
	}

	public OffsetDateTime getCreated() {
		return created;
	}

	public void setCreated(final OffsetDateTime created) {
		this.created = created;
	}

	public AccessLogEntity withCreated(final OffsetDateTime created) {
		this.created = created;
		return this;
	}

	public String getMunicipalityId() {
		return municipalityId;
	}

	public void setMunicipalityId(final String municipalityId) {
		this.municipalityId = municipalityId;
	}

	public AccessLogEntity withMunicipalityId(final String municipalityId) {
		this.municipalityId = municipalityId;
		return this;
	}

	public AccessAction getAction() {
		return action;
	}

	public void setAction(final AccessAction action) {
		this.action = action;
	}

	public AccessLogEntity withAction(final AccessAction action) {
		this.action = action;
		return this;
	}

	public AccessSource getSource() {
		return source;
	}

	public void setSource(final AccessSource source) {
		this.source = source;
	}

	public AccessLogEntity withSource(final AccessSource source) {
		this.source = source;
		return this;
	}

	public AccessObjectType getObjectType() {
		return objectType;
	}

	public void setObjectType(final AccessObjectType objectType) {
		this.objectType = objectType;
	}

	public AccessLogEntity withObjectType(final AccessObjectType objectType) {
		this.objectType = objectType;
		return this;
	}

	public String getObjectId() {
		return objectId;
	}

	public void setObjectId(final String objectId) {
		this.objectId = objectId;
	}

	public AccessLogEntity withObjectId(final String objectId) {
		this.objectId = objectId;
		return this;
	}

	public String getPartyId() {
		return partyId;
	}

	public void setPartyId(final String partyId) {
		this.partyId = partyId;
	}

	public AccessLogEntity withPartyId(final String partyId) {
		this.partyId = partyId;
		return this;
	}

	public String getServiceId() {
		return serviceId;
	}

	public void setServiceId(final String serviceId) {
		this.serviceId = serviceId;
	}

	public AccessLogEntity withServiceId(final String serviceId) {
		this.serviceId = serviceId;
		return this;
	}

	public AccessView getView() {
		return view;
	}

	public void setView(final AccessView view) {
		this.view = view;
	}

	public AccessLogEntity withView(final AccessView view) {
		this.view = view;
		return this;
	}

	public String getClientId() {
		return clientId;
	}

	public void setClientId(final String clientId) {
		this.clientId = clientId;
	}

	public AccessLogEntity withClientId(final String clientId) {
		this.clientId = clientId;
		return this;
	}

	public String getSentBy() {
		return sentBy;
	}

	public void setSentBy(final String sentBy) {
		this.sentBy = sentBy;
	}

	public AccessLogEntity withSentBy(final String sentBy) {
		this.sentBy = sentBy;
		return this;
	}

	public String getSentByType() {
		return sentByType;
	}

	public void setSentByType(final String sentByType) {
		this.sentByType = sentByType;
	}

	public AccessLogEntity withSentByType(final String sentByType) {
		this.sentByType = sentByType;
		return this;
	}

	public String getReference() {
		return reference;
	}

	public void setReference(final String reference) {
		this.reference = reference;
	}

	public AccessLogEntity withReference(final String reference) {
		this.reference = reference;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final AccessLogEntity that = (AccessLogEntity) o;
		return Objects.equals(id, that.id) && Objects.equals(created, that.created) && Objects.equals(municipalityId, that.municipalityId) && Objects.equals(action, that.action) && Objects.equals(source, that.source) && Objects.equals(objectType,
			that.objectType) && Objects.equals(objectId, that.objectId) && Objects.equals(partyId, that.partyId) && Objects.equals(serviceId, that.serviceId) && Objects.equals(view, that.view) && Objects.equals(clientId, that.clientId) && Objects.equals(
				sentBy, that.sentBy) && Objects.equals(sentByType, that.sentByType) && Objects.equals(reference, that.reference);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, created, municipalityId, action, source, objectType, objectId, partyId, serviceId, view, clientId, sentBy, sentByType, reference);
	}

	@Override
	public String toString() {
		return "AccessLogEntity{" +
			"id='" + id + '\'' +
			", created=" + created +
			", municipalityId='" + municipalityId + '\'' +
			", action=" + action +
			", source=" + source +
			", objectType=" + objectType +
			", objectId='" + objectId + '\'' +
			", partyId='" + partyId + '\'' +
			", serviceId='" + serviceId + '\'' +
			", view=" + view +
			", clientId='" + clientId + '\'' +
			", sentBy='" + sentBy + '\'' +
			", sentByType='" + sentByType + '\'' +
			", reference='" + reference + '\'' +
			'}';
	}
}
