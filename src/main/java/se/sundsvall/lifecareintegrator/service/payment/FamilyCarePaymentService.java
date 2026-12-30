package se.sundsvall.lifecareintegrator.service.payment;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentOptions;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisterPaymentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisteredPaymentsResponse;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCreatedPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import se.sundsvall.lifecareintegrator.service.AccessLogService;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.PAYMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toServiceObject;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.findSamePayment;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentViewMapper.toPaymentOptions;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentViewMapper.toRegisteredPayments;

/**
 * A service's payments in Lifecare: what a new one can be registered with, the ones registered, and registering one
 * the way Lifecare's web app does. Payment/Create moves money and is never retried.
 */
@Service
public class FamilyCarePaymentService {

	static final String NO_PROPOSAL = "Lifecare answered no payment proposal for the service";
	static final String NO_PERSON_OR_PAY_DATE = "Lifecare answered a payment proposal without the service's person or a payment date";
	static final String NO_HOUSEHOLD = "The service's person has no household in Lifecare on the payment date";
	static final String SAME_PAYMENT = "Lifecare already has a payment with the same amount, month, payment date and account, with id %s";
	static final String CREATE_UNANSWERED = "Lifecare did not confirm the payment was registered. Check the service's payments in Lifecare before registering it again";
	static final String CREATED_WITHOUT_ID = "Lifecare registered the payment but answered without its id. Check the service's payments in Lifecare before registering it again";

	private static final Logger LOG = LoggerFactory.getLogger(FamilyCarePaymentService.class);
	private static final Set<HttpStatus> LIFECARE_REFUSALS = Set.of(BAD_REQUEST, FORBIDDEN, NOT_FOUND, UNPROCESSABLE_CONTENT);

	private final ProfessionalWebIntegration integration;
	private final AccessLogService accessLogService;

	public FamilyCarePaymentService(final ProfessionalWebIntegration integration, final AccessLogService accessLogService) {
		this.integration = integration;
		this.accessLogService = accessLogService;
	}

	public PaymentOptions getPaymentOptions(final String municipalityId, final long serviceId) {
		final var options = toPaymentOptions(readProposal(serviceId), integration.getLatestPaymentList(serviceId));
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, PAYMENT_PROPOSAL)));
		return options;
	}

	public RegisteredPaymentsResponse getRegisteredPayments(final String municipalityId, final long serviceId) {
		final var payments = toRegisteredPayments(integration.getLatestPaymentList(serviceId));
		accessLogService.logReads(municipalityId, payments.stream()
			.map(payment -> toFamilyCareObject(PAYMENT, payment.getId(), null, (int) serviceId))
			.toList());
		return RegisteredPaymentsResponse.create().withPayments(payments);
	}

	/**
	 * Registers the payment after the checks Lifecare's web app makes, and refuses one Lifecare already has standing.
	 *
	 * @return the payment's id in Lifecare, as the create answer
	 */
	public CreateResponse registerPayment(final String municipalityId, final long serviceId, final RegisterPaymentRequest request) {
		final var body = PaymentBodyBuilder.build(readProposal(serviceId), request);
		if (lacksPersonOrPayDate(body)) {
			throw Problem.valueOf(BAD_GATEWAY, NO_PERSON_OR_PAY_DATE);
		}
		if (!integration.hasHouseholdThisDate(body.susPersonId(), body.payDate())) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, NO_HOUSEHOLD);
		}
		findSamePayment(integration.getLatestPaymentList(serviceId), body).ifPresent(same -> {
			throw Problem.valueOf(CONFLICT, SAME_PAYMENT.formatted(same.paymentId()));
		});
		final int paymentId = createInLifecare(serviceId, body)
			.map(LifecareCreatedPayment::paymentId)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, CREATED_WITHOUT_ID));
		accessLogService.logWrite(municipalityId, CREATE, toFamilyCareObject(PAYMENT, paymentId, null, (int) serviceId));
		return CreateResponse.create().withId(paymentId);
	}

	private LifecarePaymentForCreate readProposal(final long serviceId) {
		return integration.getPaymentForCreate(serviceId)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_PROPOSAL));
	}

	private static boolean lacksPersonOrPayDate(final LifecarePayment body) {
		return !StringUtils.hasText(body.susPersonId()) || !StringUtils.hasText(body.payDate());
	}

	/** A create is never retried: a call Lifecare never answered may still have registered the payment. */
	private Optional<LifecareCreatedPayment> createInLifecare(final long serviceId, final LifecarePayment body) {
		try {
			return integration.createPayment(serviceId, body);
		} catch (final RuntimeException e) {
			if (e instanceof final ThrowableProblem problem && LIFECARE_REFUSALS.contains(problem.getStatus())) {
				throw e;
			}
			if (e instanceof CallNotPermittedException) {
				throw e;
			}
			LOG.warn("Payment/Create on service {} failed ({})", serviceId, e.getClass().getSimpleName());
			throw Problem.valueOf(BAD_GATEWAY, CREATE_UNANSWERED);
		}
	}
}
