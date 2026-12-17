package se.sundsvall.supportmanagement.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.support.Identifier;

import static org.springframework.http.HttpStatus.FORBIDDEN;

/**
 * Holds a caller identified by a verified token to the operations open to them.
 * <p>
 * A caller named in {@code X-Sent-By} is named by the application calling, which is trusted to have decided what the
 * person may do: the case workers' own application lets a person into a namespace by the groups of their login. A
 * token says who the person is and nothing more. Anyone the identity provider issues a token for may present one, so
 * for such a caller the decision has to be made here. Only the operations marked {@link OpenToTokenCaller} are reached,
 * and the rest are refused with 403. Which errands an open operation reaches is decided where the errand is read, by
 * {@link se.sundsvall.supportmanagement.service.AccessControlService}.
 * <p>
 * A caller that is not identified by a token is not looked at here, and reaches what it reached before.
 */
@Component
public class TokenCallerInterceptor implements HandlerInterceptor {

	static final String NOT_OPEN = "This operation is not open to a caller identified by a token";

	@Override
	public boolean preHandle(final HttpServletRequest request, final HttpServletResponse response, final Object handler) {
		// Anything but a controller method serves no errand data: the documentation, the error page
		if (Identifier.getVerified().isPresent() && handler instanceof final HandlerMethod handlerMethod && !handlerMethod.hasMethodAnnotation(OpenToTokenCaller.class)) {
			throw Problem.valueOf(FORBIDDEN, NOT_OPEN);
		}
		return true;
	}
}
