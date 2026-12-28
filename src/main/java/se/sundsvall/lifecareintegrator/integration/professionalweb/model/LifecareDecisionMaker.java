package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** Someone Lifecare lets make a decision on the service. The id is the caseworker's signature. */
public class LifecareDecisionMaker {

	private String id;

	private String name;

	private String title;

	public String getId() {
		return id;
	}

	public void setId(final String id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(final String title) {
		this.title = title;
	}
}
