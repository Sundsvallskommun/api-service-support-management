package se.sundsvall.supportmanagement.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.supportmanagement.service.AccessControlService;

import static java.util.Collections.emptyMap;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static se.sundsvall.dept44.jwtverification.JwtVerificationFilter.VERIFIED_IDENTIFIER_ATTRIBUTE;

/**
 * Holds a caller identified by a verified token to the operations open to them.
 * <p>
 * A caller named in {@code X-Sent-By} is named by the application calling, which is trusted to have decided what the
 * person may do: the case workers' own application lets a person into a namespace by the groups of their login. A
 * token says who the person is and nothing more. Anyone the identity provider issues a token for may present one, so
 * for such a caller the decision has to be made here:
 * <ul>
 * <li>only the operations marked {@link OpenToTokenCaller} are reached, and the rest are refused with 403;</li>
 * <li>in a namespace with access control on, the rules of the namespace decide, as for any caller;</li>
 * <li>in a namespace without it, where nothing would hold the caller back, an errand is reached only by the person
 * it is assigned to and the person who reported it. To anyone else it does not exist.</li>
 * </ul>
 * A caller that is not identified by a token is not looked at here, and reaches what it reached before.
 */
@Component
public class TokenCallerInterceptor implements HandlerInterceptor {

	static final String NOT_OPEN = "This operation is not open to a caller identified by a token";

	private static final String MUNICIPALITY_ID = "municipalityId";
	private static final String NAMESPACE = "namespace";
	private static final String ERRAND_ID = "errandId";

	private final AccessControlService accessControlService;

	/**
	 * {@code @Lazy} to break a construction cycle. The access control service is built on a client of another service,
	 * and building that client asks for the configuration of the web layer, of which this interceptor is a part. The
	 * service is first reached for when a request arrives, long after it has been built.
	 */
	public TokenCallerInterceptor(@Lazy final AccessControlService accessControlService) {
		this.accessControlService = accessControlService;
	}

	@Override
	public boolean preHandle(final HttpServletRequest request, final HttpServletResponse response, final Object handler) {
		// Anything but a controller method serves no errand data: the documentation, the error page
		if (isNull(request.getAttribute(VERIFIED_IDENTIFIER_ATTRIBUTE)) || !(handler instanceof final HandlerMethod handlerMethod)) {
			return true;
		}

		if (!handlerMethod.hasMethodAnnotation(OpenToTokenCaller.class)) {
			throw Problem.valueOf(FORBIDDEN, NOT_OPEN);
		}

		final var variables = pathVariables(request);
		final var namespace = variables.get(NAMESPACE);
		final var errandId = variables.get(ERRAND_ID);
		if (nonNull(namespace) && nonNull(errandId)) {
			accessControlService.verifyTokenCallerReach(namespace, variables.get(MUNICIPALITY_ID), errandId);
		}

		return true;
	}

	@SuppressWarnings("unchecked")
	private static Map<String, String> pathVariables(final HttpServletRequest request) {
		return request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE) instanceof final Map<?, ?> variables
			? (Map<String, String>) variables
			: emptyMap();
	}
}
