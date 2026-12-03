package se.sundsvall.lifecareintegrator.api.model.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "The id of the created resource in Lifecare FC")
public class CreateResponse {

	@Schema(description = "The id of the created resource in Lifecare FC", examples = "12345")
	private Integer id;

	public static CreateResponse create() {
		return new CreateResponse();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public CreateResponse withId(final Integer id) {
		this.id = id;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final CreateResponse that = (CreateResponse) o;
		return Objects.equals(id, that.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id);
	}

	@Override
	public String toString() {
		return "CreateResponse{" +
			"id=" + id +
			'}';
	}
}
