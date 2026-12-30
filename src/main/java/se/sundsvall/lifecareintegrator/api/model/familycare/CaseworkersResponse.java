package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The caseworker user accounts in the Lifecare family care system")
public class CaseworkersResponse {

	@ArraySchema(schema = @Schema(description = "The caseworkers"))
	private List<Caseworker> caseworkers;

	public static CaseworkersResponse create() {
		return new CaseworkersResponse();
	}

	public List<Caseworker> getCaseworkers() {
		return caseworkers;
	}

	public void setCaseworkers(final List<Caseworker> caseworkers) {
		this.caseworkers = caseworkers;
	}

	public CaseworkersResponse withCaseworkers(final List<Caseworker> caseworkers) {
		this.caseworkers = caseworkers;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final CaseworkersResponse that = (CaseworkersResponse) o;
		return Objects.equals(caseworkers, that.caseworkers);
	}

	@Override
	public int hashCode() {
		return Objects.hash(caseworkers);
	}

	@Override
	public String toString() {
		return "CaseworkersResponse{" +
			"caseworkers=" + caseworkers +
			'}';
	}
}
