package se.sundsvall.lifecareintegrator.service.reminder;

import generated.se.sundsvall.familycare.PersonBasedPersonDTO;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.ReminderOptions;
import se.sundsvall.lifecareintegrator.api.model.familycare.RemindersResponse;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedReminder;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminder;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderCaseworker;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderCode;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderList;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderOptions;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderProposal;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.reminder.ReminderBodyBuilder.ReminderTarget;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.DELETE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.REMINDER_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toServiceObject;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderBodyBuilder.buildChanged;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderBodyBuilder.buildCreated;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderViewMapper.orEmpty;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderViewMapper.toReminderOptions;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderViewMapper.toReminders;

/**
 * A service's reminders (bevakningar) in Lifecare: the ones on it, what a reminder can have, and creating, changing and
 * removing one the way Lifecare's web app does. A new reminder is always a manual one on the service itself
 * (IFO.Insats, Manuell bevakning insats), for the service's own caseworker. A change or removal is made only to a
 * reminder Lifecare lists for the service.
 */
@Service
public class FamilyCareReminderService {

	static final String SERVICE_OBJECT_TYPE = "IFO.Insats";
	static final String SERVICE_REMINDER_TYPE = "Manuell bevakning insats";

	static final String PAST_DATE = "The reminder date cannot be in the past";
	static final String NO_MANUAL_REMINDER = "Lifecare allows no manual reminder on the service";
	static final String NO_CASEWORKER = "The service has no caseworker in Lifecare to be reminded";
	static final String UNKNOWN_CODE = "The priority or status is not an active one in Lifecare";
	static final String NOT_ON_SERVICE = "The reminder is not on the service in Lifecare";
	static final String NO_PROPOSAL = "Lifecare answered no reminder proposal for the service";
	static final String NO_REMINDER_FOR_EDIT = "Lifecare answered reminder %s without the reminder";

	private final ProfessionalWebIntegration integration;
	private final PartyIntegration partyIntegration;
	private final FamilyCareIntegration familyCareIntegration;
	private final AccessLogService accessLogService;
	private final Clock clock;

	public FamilyCareReminderService(final ProfessionalWebIntegration integration, final PartyIntegration partyIntegration, final FamilyCareIntegration familyCareIntegration,
		final AccessLogService accessLogService, final Clock clock) {
		this.integration = integration;
		this.partyIntegration = partyIntegration;
		this.familyCareIntegration = familyCareIntegration;
		this.accessLogService = accessLogService;
		this.clock = clock;
	}

	public RemindersResponse getReminders(final String municipalityId, final long serviceId) {
		final var list = integration.getRemindersForService(serviceId);
		list.ifPresent(answer -> accessLogService.logReads(municipalityId, orEmpty(answer.reminders()).stream()
			.map(reminder -> toFamilyCareObject(REMINDER, reminder.reminderId(), null, (int) serviceId))
			.toList()));
		return RemindersResponse.create().withReminders(list.map(ReminderViewMapper::toReminders).orElse(List.of()));
	}

	public ReminderOptions getReminderOptions(final String municipalityId, final long serviceId) {
		final var options = toReminderOptions(readProposal(serviceId));
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, REMINDER_PROPOSAL)));
		return options;
	}

	/**
	 * Creates a reminder on the service for the person, for the service's own caseworker. A second call creates a second
	 * reminder. Lifecare answers the create without the new reminder's id, so the id is the one reminder on the service
	 * that was not there before.
	 *
	 * @return the new reminder's id, or empty when not exactly one new reminder is on the service
	 */
	public Optional<CreateResponse> createReminder(final String municipalityId, final long serviceId, final CreateReminderRequest request) {
		if (isPast(request.getReminderDate())) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, PAST_DATE);
		}
		final var proposal = readProposal(serviceId);
		final var blank = Optional.ofNullable(proposal.reminderForAdd()).orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_PROPOSAL));
		final var target = resolveTarget(proposal, blank);
		final var options = proposal.options();
		requireActiveCodeText(options, LifecareReminderOptions::reminderPriorityTypes, request.getPriority());
		requireActiveCodeText(options, LifecareReminderOptions::reminderStatusTypes, request.getStatus());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, request.getPartyId());
		final var personName = familyCareIntegration.getPerson(personNumber).map(PersonBasedPersonDTO::getName).orElse("");

		final var before = readReminderIds(serviceId);
		integration.createReminder(buildCreated(blank, target, personNumber, personName, request));
		final var reminderId = findNewReminderId(before, readReminderIds(serviceId));
		accessLogService.logWrite(municipalityId, CREATE, toFamilyCareObject(REMINDER, reminderId.orElse(null), request.getPartyId(), (int) serviceId));
		return reminderId.map(id -> CreateResponse.create().withId(id));
	}

	/**
	 * Changes a reminder on the service: its date, text, priority or status, which is also how one is marked done. A
	 * changed date may not be in the past; an unchanged one may, so an overdue reminder can still be marked done.
	 */
	public void changeReminder(final String municipalityId, final long serviceId, final long reminderId, final ChangeReminderRequest request) {
		requireOnService(serviceId, reminderId);
		final var current = integration.getReminderForEdit(reminderId)
			.map(LifecareReminderForEdit::reminder)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_REMINDER_FOR_EDIT.formatted(reminderId)));
		final var dateChanged = !Objects.equals(current.reminderDate(), request.getReminderDate().toString());
		if (dateChanged && isPast(request.getReminderDate())) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, PAST_DATE);
		}
		final var options = readProposal(serviceId).options();
		final var priorityText = requireActiveCodeText(options, LifecareReminderOptions::reminderPriorityTypes, request.getPriority());
		final var statusText = requireActiveCodeText(options, LifecareReminderOptions::reminderStatusTypes, request.getStatus());

		integration.updateReminder(buildChanged(current, request, dateChanged, priorityText, statusText));
		accessLogService.logWrite(municipalityId, UPDATE, toFamilyCareObject(REMINDER, (int) reminderId, null, (int) serviceId));
	}

	public void removeReminder(final String municipalityId, final long serviceId, final long reminderId) {
		requireOnService(serviceId, reminderId);
		integration.removeReminder(reminderId);
		accessLogService.logWrite(municipalityId, DELETE, toFamilyCareObject(REMINDER, (int) reminderId, null, (int) serviceId));
	}

	private LifecareReminderProposal readProposal(final long serviceId) {
		return integration.getReminderProposalForService(serviceId)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_PROPOSAL));
	}

	private List<Integer> readReminderIds(final long serviceId) {
		return integration.getRemindersForService(serviceId)
			.map(LifecareReminderList::reminders)
			.map(ReminderViewMapper::orEmpty)
			.orElse(List.of())
			.stream()
			.map(LifecareListedReminder::reminderId)
			.filter(Objects::nonNull)
			.toList();
	}

	private static Optional<Integer> findNewReminderId(final List<Integer> before, final List<Integer> after) {
		final var added = after.stream().filter(id -> !before.contains(id)).toList();
		if (added.size() != 1) {
			return Optional.empty();
		}
		return Optional.of(added.getFirst());
	}

	private void requireOnService(final long serviceId, final long reminderId) {
		final var onService = readReminderIds(serviceId).contains((int) reminderId);
		if (!onService) {
			throw Problem.valueOf(NOT_FOUND, NOT_ON_SERVICE);
		}
	}

	/** The service the blank reminder is bound to, its manual reminder type and its caseworker. */
	private static ReminderTarget resolveTarget(final LifecareReminderProposal proposal, final LifecareReminder blank) {
		final var objectType = orEmpty(proposal.reminderTypeObjects()).stream()
			.filter(candidate -> Objects.equals(candidate.id(), blank.mainObjectType()))
			.filter(candidate -> SERVICE_OBJECT_TYPE.equals(candidate.text()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_MANUAL_REMINDER));
		final var service = orEmpty(objectType.associations()).stream()
			.filter(candidate -> candidate.key() != null && candidate.key().equals(blank.mainObjectId()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_MANUAL_REMINDER));
		final var reminderType = orEmpty(service.reminderTypes()).stream()
			.filter(candidate -> Boolean.TRUE.equals(candidate.isActive()))
			.filter(candidate -> candidate.id() != null)
			.filter(candidate -> SERVICE_REMINDER_TYPE.equals(candidate.text()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_MANUAL_REMINDER));
		final var caseworkerId = Optional.ofNullable(service.caseworkerId())
			.filter(StringUtils::hasText)
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_CASEWORKER));
		final var caseworkerName = Optional.ofNullable(proposal.options())
			.map(LifecareReminderOptions::reminderCaseworkers)
			.map(ReminderViewMapper::orEmpty)
			.orElse(List.of())
			.stream()
			.filter(candidate -> caseworkerId.equals(candidate.id()))
			.map(LifecareReminderCaseworker::name)
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(caseworkerId);

		return new ReminderTarget(objectType.id(), objectType.text(), Integer.parseInt(service.key()), caseworkerId, caseworkerName, reminderType.id(),
			reminderType.text());
	}

	/** The text of the active code picked in one of the proposal's code lists, or a 422 when the code is not one. */
	private static String requireActiveCodeText(final LifecareReminderOptions options, final Function<LifecareReminderOptions, List<LifecareReminderCode>> toCodes,
		final Integer code) {
		return Optional.ofNullable(options)
			.map(toCodes)
			.map(ReminderViewMapper::orEmpty)
			.orElse(List.of())
			.stream()
			.filter(candidate -> Boolean.TRUE.equals(candidate.isActive()))
			.filter(candidate -> code.equals(candidate.code()))
			.findFirst()
			.map(candidate -> Optional.ofNullable(candidate.text()).orElse(""))
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, UNKNOWN_CODE));
	}

	private boolean isPast(final LocalDate date) {
		return date.isBefore(LocalDate.now(clock));
	}
}
