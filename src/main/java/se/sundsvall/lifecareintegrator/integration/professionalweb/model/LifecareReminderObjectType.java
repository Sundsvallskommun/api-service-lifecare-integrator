package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/** A type of object a reminder can be on, such as IFO.Insats, with the objects of that type. */
public record LifecareReminderObjectType(
	Integer id,
	String text,
	List<LifecareReminderAssociation> associations) {
}
