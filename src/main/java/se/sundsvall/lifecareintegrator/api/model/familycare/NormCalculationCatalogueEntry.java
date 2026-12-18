package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "An entry in one of Lifecare's catalogues")
public class NormCalculationCatalogueEntry {

	@Schema(description = "The entry's id in Lifecare", examples = "11")
	private Integer id;

	@Schema(description = "The entry's name", examples = "Lön efter skatt")
	private String name;

	public static NormCalculationCatalogueEntry create() {
		return new NormCalculationCatalogueEntry();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public NormCalculationCatalogueEntry withId(final Integer id) {
		this.id = id;
		return this;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public NormCalculationCatalogueEntry withName(final String name) {
		this.name = name;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationCatalogueEntry that = (NormCalculationCatalogueEntry) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(name, that.name);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, name);
	}

	@Override
	public String toString() {
		return "NormCalculationCatalogueEntry{" +
			"id=" + id +
			", name='" + name + '\'' +
			'}';
	}
}
