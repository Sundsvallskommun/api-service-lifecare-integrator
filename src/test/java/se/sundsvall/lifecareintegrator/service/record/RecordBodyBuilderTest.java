package se.sundsvall.lifecareintegrator.service.record;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeRecordRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateDocumentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateJournalNoteRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecord;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.FOR_EDIT;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.PROPOSED_DOCUMENT;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.PROPOSED_NOTE;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.read;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.toTree;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.tree;

class RecordBodyBuilderTest {

	private static final LifecareNoteProposal NOTES = read(PROPOSED_NOTE, LifecareNoteProposal.class);
	private static final LifecareDocumentProposal DOCUMENTS = read(PROPOSED_DOCUMENT, LifecareDocumentProposal.class);

	@Test
	void buildJournalNoteFillsTheBlankNote() {
		final var journalNoteType = NOTES.documentNoteTypes().getFirst();

		final var body = RecordBodyBuilder.buildJournalNote(NOTES.documentJournalNote(), journalNoteType,
			CreateJournalNoteRequest.create().withContent("<p>Hej</p>").withNoteTypeCode(1));

		final var expected = (ObjectNode) tree(PROPOSED_NOTE).get("documentJournalNote");
		expected.put("content", "<p>Hej</p>");
		expected.put("title", "Journalanteckning");
		expected.put("noteTypeCode", 1);
		expected.put("protected", false);
		assertThat(toTree(body)).isEqualTo(expected);
	}

	@Test
	void buildJournalNoteTakesWhatTheCaseworkerGave() {
		final var request = CreateJournalNoteRequest.create().withContent("<p>Hej</p>").withNoteTypeCode(1).withTitle(" Telefonsamtal ")
			.withOccurenceTime("11:50").withOccurenceDate(LocalDate.parse("2026-09-20")).withWriteProtected(true);

		final var body = RecordBodyBuilder.buildJournalNote(NOTES.documentJournalNote(), NOTES.documentNoteTypes().getFirst(), request);

		assertThat(body.title()).isEqualTo("Telefonsamtal");
		assertThat(body.occurenceTime()).isEqualTo("11:50");
		assertThat(body.occurenceDate()).isEqualTo("2026-09-20");
		assertThat(body.isProtected()).isTrue();
	}

	@Test
	void buildJournalNoteFollowsTheNoteTypeOnWriteProtection() {
		final var decisionType = NOTES.documentNoteTypes().get(1);

		assertThat(RecordBodyBuilder.buildJournalNote(NOTES.documentJournalNote(), decisionType, CreateJournalNoteRequest.create().withContent("x").withTitle("  ")))
			.satisfies(body -> {
				assertThat(body.isProtected()).isTrue();
				assertThat(body.title()).isEqualTo("Beslut");
			});
		assertThat(RecordBodyBuilder.buildJournalNote(NOTES.documentJournalNote(), decisionType, CreateJournalNoteRequest.create().withContent("x").withWriteProtected(false))
			.isProtected()).isFalse();
	}

	@Test
	void buildDocumentFillsTheBlankDocument() {
		final var letterType = DOCUMENTS.documentTypes().get(3);

		final var body = RecordBodyBuilder.buildDocument(DOCUMENTS.document(), letterType, CreateDocumentRequest.create().withContent("<p>Hej</p>").withDocumentTypeCode(13));

		final var expected = (ObjectNode) tree(PROPOSED_DOCUMENT).get("document");
		expected.put("content", "<p>Hej</p>");
		expected.put("title", "BE Brev");
		expected.put("documentTypeCode", 13);
		expected.put("protected", false);
		assertThat(toTree(body)).isEqualTo(expected);
	}

	@Test
	void buildDocumentTakesTheDateOnlyWhenTheTypeAllowsIt() {
		final var request = CreateDocumentRequest.create().withContent("<p>Hej</p>").withTitle(" Beslut om bistånd ").withOccurenceDate(LocalDate.parse("2026-09-20"))
			.withWriteProtected(true);

		final var letter = RecordBodyBuilder.buildDocument(DOCUMENTS.document(), DOCUMENTS.documentTypes().get(3), request);
		final var fixedDate = RecordBodyBuilder.buildDocument(DOCUMENTS.document(), DOCUMENTS.documentTypes().get(1), request);

		assertThat(letter.title()).isEqualTo("Beslut om bistånd");
		assertThat(letter.occurenceDate()).isEqualTo("2026-09-20");
		assertThat(letter.isProtected()).isTrue();
		assertThat(fixedDate.occurenceDate()).isEqualTo("2026-09-23");
	}

	@Test
	void buildDocumentFollowsTheDocumentTypeOnWriteProtection() {
		assertThat(RecordBodyBuilder.buildDocument(DOCUMENTS.document(), DOCUMENTS.documentTypes().get(1), CreateDocumentRequest.create().withContent("x")).isProtected())
			.isTrue();
	}

	@Test
	void buildChangedChangesOnlyTheEditedFields() {
		final var current = read(FOR_EDIT, LifecareRecord.class);

		final var changed = RecordBodyBuilder.buildChanged(current,
			ChangeRecordRequest.create().withContent("<p>new</p>").withOccurenceDate(LocalDate.parse("2026-09-23")).withTime("09:02"));

		final var expected = (ObjectNode) tree(FOR_EDIT);
		expected.put("content", "<p>new</p>");
		expected.put("occurenceDate", "2026-09-23");
		expected.put("time", "09:02");
		expected.put("occurenceTime", "09:02");
		assertThat(toTree(changed)).isEqualTo(expected);
	}

	@Test
	void buildChangedKeepsDateAndTimeWhenLeftOutAndWriteProtectsOnRequest() {
		final var current = read(FOR_EDIT, LifecareRecord.class);

		final var changed = RecordBodyBuilder.buildChanged(current, ChangeRecordRequest.create().withContent("<p>x</p>").withWriteProtected(true));

		assertThat(changed.occurenceDate()).isEqualTo("2026-09-01");
		assertThat(changed.time()).isEqualTo("08:00");
		assertThat(changed.occurenceTime()).isEqualTo("08:00");
		assertThat(changed.isProtected()).isTrue();
	}

	@Test
	void buildChangedNeverTakesWriteProtectionOff() {
		final var current = read(FOR_EDIT, LifecareRecord.class, json -> json.put("protected", true));

		assertThat(RecordBodyBuilder.buildChanged(current, ChangeRecordRequest.create().withContent("x").withWriteProtected(false)).isProtected()).isTrue();
	}
}
