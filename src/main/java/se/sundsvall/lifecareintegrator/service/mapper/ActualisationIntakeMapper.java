package se.sundsvall.lifecareintegrator.service.mapper;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.common.Lookup;
import se.sundsvall.lifecareintegrator.api.model.familycare.ActualisationProposal;
import se.sundsvall.lifecareintegrator.api.model.familycare.ActualisationType;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationIntakeRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.Organization;
import se.sundsvall.lifecareintegrator.api.model.familycare.ProposalCase;

import static java.lang.Boolean.TRUE;
import static java.util.Collections.emptyList;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

public final class ActualisationIntakeMapper {

	static final String NOT_IN_CATALOGUE = "Lifecare offers no actualisation %s named '%s'";

	private ActualisationIntakeMapper() {}

	/**
	 * The actualisation the intake asks for, with each catalogue name turned into the id the proposal offers for it. Reason
	 * and from-who come from the chosen type's own lists. A name the proposal lacks is refused with 422.
	 */
	public static CreateActualisationRequest toCreateActualisationRequest(final CreateActualisationIntakeRequest intake, final ActualisationProposal proposal,
		final String caseworkerId) {

		final var offered = Optional.ofNullable(proposal).orElseGet(ActualisationProposal::create);
		final var type = findByName(offered.getActualisationTypes(), ActualisationType::getId, ActualisationType::getName, intake.getTypeName(), "type");
		final var reason = findByName(type.getReasons(), Lookup::getId, Lookup::getName, intake.getReasonName(), "reason");
		final var fromWho = findByName(type.getFromWho(), Lookup::getId, Lookup::getName, intake.getFromWhoName(), "from-who value");
		final var organisation = findByName(offered.getOrganizations(), Organization::getId, Organization::getName, intake.getOrganisationName(), "organisation");

		final var request = CreateActualisationRequest.create()
			.withPartyId(intake.getPartyId())
			.withDate(intake.getDate())
			.withCaseworkerId(caseworkerId)
			.withTypeId(type.getId())
			.withReasonId(reason.getId())
			.withFromWhoId(fromWho.getId())
			.withOrganisationId(organisation.getId())
			.withOrganisationUnitId(organisation.getUnitId());

		if (TRUE.equals(type.getSpecifyTypeMandatory())) {
			request.setSpecifiesId(findFirstId(offered.getSpecifyTypes()));
		}
		if (TRUE.equals(type.getWorkingStatus())) {
			request.setWorkingStatusId(findFirstNamedId(offered.getWorkingStatus()));
		}
		if (TRUE.equals(intake.getLinkExistingCases())) {
			findLinkedId(offered.getServices(), type.getServiceTypes()).ifPresentOrElse(request::setServiceId,
				() -> findLinkedId(offered.getInvestigations(), type.getInvestigationTypes()).ifPresent(request::setInvestigationId));
		}
		return request;
	}

	private static <T> T findByName(final List<T> candidates, final Function<T, Integer> idOf, final Function<T, String> nameOf, final String wanted, final String field) {
		return Optional.ofNullable(candidates).orElse(emptyList()).stream()
			.filter(Objects::nonNull)
			.filter(candidate -> idOf.apply(candidate) != null)
			.filter(candidate -> toComparableName(nameOf.apply(candidate)).equals(toComparableName(wanted)))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NOT_IN_CATALOGUE.formatted(field, wanted)));
	}

	/**
	 * The first case whose type the actualisation type accepts. Lifecare takes one link only, and refuses a link of a type
	 * it does not accept.
	 */
	private static Optional<Integer> findLinkedId(final List<ProposalCase> cases, final List<Lookup> acceptedTypes) {
		final Set<Integer> accepted = Optional.ofNullable(acceptedTypes).orElse(emptyList()).stream()
			.filter(Objects::nonNull)
			.map(Lookup::getId)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		return Optional.ofNullable(cases).orElse(emptyList()).stream()
			.filter(Objects::nonNull)
			.filter(proposalCase -> proposalCase.getId() != null)
			.filter(proposalCase -> accepted.contains(proposalCase.getType()))
			.findFirst()
			.map(ProposalCase::getId);
	}

	private static Integer findFirstId(final List<Lookup> candidates) {
		return Optional.ofNullable(candidates).orElse(emptyList()).stream()
			.filter(Objects::nonNull)
			.map(Lookup::getId)
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(null);
	}

	/**
	 * Lifecare's working status list leads with an unnamed placeholder meaning no status, which a type requiring one
	 * refuses.
	 */
	private static Integer findFirstNamedId(final List<Lookup> candidates) {
		return Optional.ofNullable(candidates).orElse(emptyList()).stream()
			.filter(Objects::nonNull)
			.filter(candidate -> candidate.getId() != null)
			.filter(candidate -> StringUtils.hasText(candidate.getName()))
			.map(Lookup::getId)
			.findFirst()
			.orElse(null);
	}

	private static String toComparableName(final String name) {
		return Optional.ofNullable(name).map(value -> value.trim().toLowerCase()).orElse("");
	}
}
