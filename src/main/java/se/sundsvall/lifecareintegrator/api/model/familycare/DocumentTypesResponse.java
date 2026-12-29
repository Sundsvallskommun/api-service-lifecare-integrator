package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The types a new document on a service can have in Lifecare")
public class DocumentTypesResponse {

	@ArraySchema(schema = @Schema(description = "The active document types that are not forms, in Lifecare's order"))
	private List<DocumentType> documentTypes;

	public static DocumentTypesResponse create() {
		return new DocumentTypesResponse();
	}

	public List<DocumentType> getDocumentTypes() {
		return documentTypes;
	}

	public void setDocumentTypes(final List<DocumentType> documentTypes) {
		this.documentTypes = documentTypes;
	}

	public DocumentTypesResponse withDocumentTypes(final List<DocumentType> documentTypes) {
		this.documentTypes = documentTypes;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final DocumentTypesResponse that = (DocumentTypesResponse) o;
		return Objects.equals(documentTypes, that.documentTypes);
	}

	@Override
	public int hashCode() {
		return Objects.hash(documentTypes);
	}

	@Override
	public String toString() {
		return "DocumentTypesResponse{" +
			"documentTypes=" + documentTypes +
			'}';
	}
}
