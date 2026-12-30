package se.sundsvall.lifecareintegrator.service.record;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import se.sundsvall.lifecareintegrator.api.model.familycare.DocumentType;
import se.sundsvall.lifecareintegrator.api.model.familycare.JournalNoteType;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContent;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordSummary;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecordList;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.FOR_EDIT;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.JSON;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.LIST;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.PROPOSED_DOCUMENT;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.PROPOSED_NOTE;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.read;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.RecordCategory.DOCUMENT;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.RecordCategory.JOURNAL_NOTE;

class RecordViewMapperTest {

	private static List<LifecareListedRecord> listInEk() {
		return RecordViewMapper.selectInAreas(read(LIST, LifecareRecordList.class), List.of("EK"));
	}

	private static LifecareListedRecord row(final String ownerTypeText) {
		return new LifecareListedRecord(1, null, null, null, null, 1, null, null, ownerTypeText, null, null, null, null, null, "JournalNote");
	}

	private static LifecareRecord record(final String json) {
		return JSON.readValue(json, LifecareRecord.class);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"EK Ekonomiskt bistånd", "EK Återansökan Digital Ekonomiskt bistånd", "ek Ekonomiskt bistånd", "  EK Ekonomiskt bistånd", "EK"
	})
	void selectInAreasKeepsARowWrittenUnderTheArea(final String ownerType) {
		assertThat(RecordViewMapper.selectInAreas(new LifecareRecordList(List.of(row(ownerType))), List.of("EK"))).hasSize(1);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {
		"Vux LVM-utredning § 7", "Vux - Anmälan LVM", "BoU Avgift föräldrar", "EKO Ekonomi", "Ekonomiskt bistånd", "   "
	})
	void selectInAreasLeavesOutAnyOtherOrUnnamedOwner(final String ownerType) {
		assertThat(RecordViewMapper.selectInAreas(new LifecareRecordList(List.of(row(ownerType))), List.of("EK"))).isEmpty();
	}

	@Test
	void selectInAreasTakesTheAreasWhateverTheirCaseAndSpacing() {
		final var list = new LifecareRecordList(List.of(row("EK Ekonomiskt bistånd"), row("Vux LVM-utredning § 7"), row("BoU Avgift föräldrar"), row("")));

		assertThat(RecordViewMapper.selectInAreas(list, List.of(" ek ", "Vux", ""))).extracting(LifecareListedRecord::ownerTypeText)
			.containsExactly("EK Ekonomiskt bistånd", "Vux LVM-utredning § 7");
	}

	@Test
	void selectInAreasOnAnAnswerWithoutRows() {
		assertThat(RecordViewMapper.selectInAreas(new LifecareRecordList(null), List.of("EK"))).isEmpty();
	}

	@Test
	void toRecordsResponseSplitsByKindWhateverTheTypeCode() {
		final var response = RecordViewMapper.toRecordsResponse(listInEk());

		// 5, 8, 11 and 12 are not written under EK.
		assertThat(response.getJournalNotes()).extracting(RecordSummary::getId).containsExactly(1, 6, 7, 9);
		assertThat(response.getDocuments()).extracting(RecordSummary::getId).containsExactly(2, 3, 4, 10);
	}

	@Test
	void toRecordJoinsDateAndTimeAndSignature() {
		final var rows = listInEk();

		assertThat(RecordViewMapper.toRecord(rows.getFirst())).isEqualTo(RecordSummary.create()
			.withId(1)
			.withTitle("Journalanteckning")
			.withDateTime("2026-09-22T17:01")
			.withType("Beslut")
			.withOwnerType("EK Ekonomiskt bistånd")
			.withResponsibleCaseworker("RPA_031DEV")
			.withModifiedBy("RPA_031DEV 2026-09-22")
			.withLocked(false)
			.withWriteProtected(true)
			.withDocumentKind("JournalNote"));
		assertThat(RecordViewMapper.toRecord(rows.get(1))).satisfies(row -> {
			assertThat(row.getDocumentKind()).isEqualTo("Pdf");
			assertThat(row.getDateTime()).isEqualTo("2026-09-21");
			assertThat(row.getModifiedBy()).isEqualTo("2026-09-21");
			assertThat(row.getResponsibleCaseworker()).isNull();
			assertThat(row.getLocked()).isTrue();
			assertThat(row.getWriteProtected()).isFalse();
		});
		assertThat(RecordViewMapper.toRecord(rows.get(3))).satisfies(row -> {
			assertThat(row.getDateTime()).isEqualTo("2026-09-20");
			assertThat(row.getModifiedBy()).isNull();
			assertThat(row.getLocked()).isFalse();
		});
	}

	@Test
	void isInCategoryAndHasText() {
		final var rows = listInEk();

		assertThat(rows.stream().filter(row -> RecordViewMapper.isInCategory(row, DOCUMENT)).filter(RecordViewMapper::hasText))
			.extracting(LifecareListedRecord::id).containsExactly(3, 10);
		assertThat(rows.stream().filter(row -> RecordViewMapper.isInCategory(row, JOURNAL_NOTE)).filter(RecordViewMapper::hasText))
			.extracting(LifecareListedRecord::id).containsExactly(1, 6, 7, 9);
	}

	@ParameterizedTest
	@MethodSource("editabilityArguments")
	void isEditable(final String json, final boolean expected) {
		assertThat(RecordViewMapper.isEditable(record(json))).isEqualTo(expected);
	}

	private static Stream<Arguments> editabilityArguments() {
		return Stream.of(
			Arguments.of("{\"protected\": false, \"locked\": false}", true),
			Arguments.of("{\"lockedSignature\": \"\", \"lockedDate\": null}", true),
			Arguments.of("{\"protected\": true}", false),
			Arguments.of("{\"locked\": true}", false),
			Arguments.of("{\"protected\": false, \"lockedSignature\": \"ebb14eri\"}", false),
			Arguments.of("{\"lockedDate\": \"2026-09-24\"}", false));
	}

	@Test
	void toRecordContentReadsContentDateAndTime() {
		assertThat(RecordViewMapper.toRecordContent(read(FOR_EDIT, LifecareRecord.class))).isEqualTo(RecordContent.create()
			.withId(7)
			.withTitle("Anteckning")
			.withContent("<p>old</p>")
			.withOccurenceDate("2026-09-01")
			.withTime("08:00")
			.withEditable(true));
	}

	@Test
	void toRecordContentTakesTheOccurenceTimeBeforeTheTimeWritten() {
		final var content = RecordViewMapper.toRecordContent(record("{\"documentId\": 1, \"time\": \"12:34\", \"occurenceTime\": \"08:00\"}"));

		assertThat(content.getTime()).isEqualTo("08:00");
		assertThat(content.getContent()).isEmpty();
		assertThat(content.getTitle()).isEmpty();
		assertThat(content.getOccurenceDate()).isEmpty();
	}

	@Test
	void toRecordContentTakesTheTimeWhenThereIsNoOccurenceTime() {
		assertThat(RecordViewMapper.toRecordContent(record("{\"documentId\": 1, \"time\": \"09:02\"}")).getTime()).isEqualTo("09:02");
	}

	@Test
	void toJournalNoteTypesListsTheActiveOnesInLifecareOrder() {
		assertThat(RecordViewMapper.toJournalNoteTypes(read(PROPOSED_NOTE, LifecareNoteProposal.class)).getNoteTypes()).containsExactly(
			JournalNoteType.create().withCode(3).withName("Beslut").withProtectedByDefault(true),
			JournalNoteType.create().withCode(1).withName("Journalanteckning").withProtectedByDefault(false));
	}

	@Test
	void toDocumentTypesListsTheWritableOnesInLifecareOrder() {
		assertThat(RecordViewMapper.toDocumentTypes(read(PROPOSED_DOCUMENT, LifecareDocumentProposal.class)).getDocumentTypes()).containsExactly(
			DocumentType.create().withCode(13).withName("BE Brev").withCanChangeOccurenceDate(true).withProtectedByDefault(false),
			DocumentType.create().withCode(4).withName("EK Utredning").withCanChangeOccurenceDate(false).withProtectedByDefault(true));
	}

	@Test
	void typesOfAProposalWithoutTypes() {
		assertThat(RecordViewMapper.toJournalNoteTypes(new LifecareNoteProposal(null, null)).getNoteTypes()).isEmpty();
		assertThat(RecordViewMapper.toDocumentTypes(new LifecareDocumentProposal(null, null)).getDocumentTypes()).isEmpty();
	}
}
