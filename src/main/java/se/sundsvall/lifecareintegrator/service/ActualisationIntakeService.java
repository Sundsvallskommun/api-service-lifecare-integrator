package se.sundsvall.lifecareintegrator.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import se.sundsvall.lifecareintegrator.api.model.familycare.ActualisationIntakeResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.CaseService;
import se.sundsvall.lifecareintegrator.api.model.familycare.Caseworker;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationIntakeRequest;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper;
import se.sundsvall.lifecareintegrator.service.mapper.ActualisationIntakeMapper;
import se.sundsvall.lifecareintegrator.service.mapper.CaseDataMapper;
import se.sundsvall.lifecareintegrator.service.mapper.ProposalMapper;
import se.sundsvall.lifecareintegrator.service.mapper.RequestMapper;
import se.sundsvall.lifecareintegrator.service.mapper.UserMapper;

import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ACTUALISATION;

/**
 * Creates an actualisation from catalogue names: looks the names up in Lifecare's proposal, finds the caseworker of the
 * person's open service and creates it, in one call.
 */
@Service
public class ActualisationIntakeService {

	static final int CASEWORKER_LOOKBACK_MONTHS = 36;
	static final int SERVICES_PAGE_SIZE = 100;
	static final int USERS_LIMIT = 1000;

	private static final Logger LOG = LoggerFactory.getLogger(ActualisationIntakeService.class);

	private final PartyIntegration partyIntegration;
	private final FamilyCareIntegration familyCareIntegration;
	private final AccessLogService accessLogService;

	public ActualisationIntakeService(final PartyIntegration partyIntegration, final FamilyCareIntegration familyCareIntegration, final AccessLogService accessLogService) {
		this.partyIntegration = partyIntegration;
		this.familyCareIntegration = familyCareIntegration;
		this.accessLogService = accessLogService;
	}

	public ActualisationIntakeResponse createActualisation(final String municipalityId, final CreateActualisationIntakeRequest intake) {
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, intake.getPartyId());
		final var proposal = ProposalMapper.toActualisationProposal(familyCareIntegration.getActualisationProposal(personNumber));
		final var request = ActualisationIntakeMapper.toCreateActualisationRequest(intake, proposal);
		final var caseworker = findCaseworker(personNumber, intake.getDate());
		request.setCaseworkerId(caseworker.map(Caseworker::getId).orElse(null));

		final var actualisationId = familyCareIntegration.createActualisation(RequestMapper.toPostAktualiseringsBodyRequest(request, personNumber));
		accessLogService.logWrite(municipalityId, CREATE, AccessedObjectMapper.toFamilyCareObject(ACTUALISATION, actualisationId, intake.getPartyId(), request.getServiceId()));

		return ActualisationIntakeResponse.create()
			.withActualisationId(actualisationId)
			.withServiceId(request.getServiceId())
			.withInvestigationId(request.getInvestigationId())
			.withCaseworker(caseworker.orElse(null));
	}

	/** Best effort: without a caseworker the actualisation is created anyway and Lifecare's default applies. */
	private Optional<Caseworker> findCaseworker(final String personNumber, final LocalDate date) {
		try {
			return findOpenServiceCaseworkerName(personNumber, date).flatMap(this::findUserByFullName);
		} catch (final RuntimeException e) {
			LOG.warn("Could not find the caseworker for an actualisation, creating it without one ({})", e.getClass().getSimpleName());
			return Optional.empty();
		}
	}

	private Optional<String> findOpenServiceCaseworkerName(final String personNumber, final LocalDate date) {
		final var services = familyCareIntegration.getServices(personNumber, date.minusMonths(CASEWORKER_LOOKBACK_MONTHS), date, SERVICES_PAGE_SIZE, 1, null);
		return CaseDataMapper.toCaseServices(services).services().stream()
			.filter(service -> isOpenOn(service, date))
			.filter(service -> StringUtils.hasText(service.getCaseworker()))
			.max(Comparator.comparing(service -> Optional.ofNullable(service.getStartDate()).orElse(LocalDate.MIN)))
			.map(service -> service.getCaseworker().trim());
	}

	private Optional<Caseworker> findUserByFullName(final String name) {
		return UserMapper.toCaseworkers(familyCareIntegration.getUsers(USERS_LIMIT, 0, null, null)).stream()
			.filter(user -> !Boolean.TRUE.equals(user.getDisabled()))
			.filter(user -> name.equalsIgnoreCase(Optional.ofNullable(user.getFullName()).map(String::trim).orElse(null)))
			.findFirst();
	}

	private static boolean isOpenOn(final CaseService service, final LocalDate date) {
		return Optional.ofNullable(service.getEndDate())
			.map(endDate -> !endDate.isBefore(date))
			.orElse(true);
	}
}
