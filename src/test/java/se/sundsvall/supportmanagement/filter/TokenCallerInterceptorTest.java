package se.sundsvall.supportmanagement.filter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static se.sundsvall.dept44.support.Identifier.Type.AD_ACCOUNT;

class TokenCallerInterceptorTest {

	private final TokenCallerInterceptor interceptor = new TokenCallerInterceptor();

	private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/");

	private final MockHttpServletResponse response = new MockHttpServletResponse();

	@AfterEach
	void tearDown() {
		Identifier.remove();
	}

	@Test
	void aCallerNamedInTheHeaderReachesWhatItReachedBefore() throws Exception {
		callerVerified(false);

		assertThat(interceptor.preHandle(request, response, handler("closed"))).isTrue();
	}

	@Test
	void aRequestWithoutACallerReachesWhatItReachedBefore() throws Exception {
		assertThat(interceptor.preHandle(request, response, handler("closed"))).isTrue();
	}

	@Test
	void aTokenCallerIsRefusedAnOperationThatIsNotOpenToIt() throws Exception {
		callerVerified(true);
		final var handler = handler("closed");

		final var problem = assertThrows(ThrowableProblem.class, () -> interceptor.preHandle(request, response, handler));

		assertThat(problem.getStatus()).isEqualTo(FORBIDDEN);
		assertThat(problem.getDetail()).isEqualTo("This operation is not open to a caller identified by a token");
	}

	@Test
	void aTokenCallerReachesAnOperationThatIsOpenToIt() throws Exception {
		callerVerified(true);

		assertThat(interceptor.preHandle(request, response, handler("open"))).isTrue();
	}

	@Test
	void whatIsNotAnOperationIsLetThrough() {
		callerVerified(true);

		assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
	}

	private static void callerVerified(final boolean verified) {
		// A caller named in the header is the same identifier, only not verified
		Identifier.set(Identifier.create().withType(AD_ACCOUNT).withValue("joe01doe").withVerified(verified));
	}

	private static HandlerMethod handler(final String method) throws NoSuchMethodException {
		return new HandlerMethod(new Operations(), Operations.class.getDeclaredMethod(method));
	}

	static class Operations {

		@OpenToTokenCaller
		void open() {
			// An operation a token caller may reach
		}

		void closed() {
			// An operation it may not
		}
	}
}
