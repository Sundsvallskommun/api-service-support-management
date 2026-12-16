package se.sundsvall.supportmanagement.filter;

import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.supportmanagement.service.AccessControlService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.dept44.problem.Problem.valueOf;
import static se.sundsvall.dept44.support.Identifier.Type.AD_ACCOUNT;

@ExtendWith(MockitoExtension.class)
class TokenCallerInterceptorTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String NAMESPACE = "MY_NAMESPACE";
	private static final String ERRAND_ID = "b82bd8ac-1507-4d9a-958d-369261eecc15";

	@Mock
	private AccessControlService accessControlServiceMock;

	@InjectMocks
	private TokenCallerInterceptor interceptor;

	private final MockHttpServletResponse response = new MockHttpServletResponse();

	@AfterEach
	void tearDown() {
		Identifier.remove();
	}

	@Test
	void aCallerNamedInTheHeaderReachesWhatItReachedBefore() throws Exception {
		final var request = request(false, Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", ERRAND_ID));

		assertThat(interceptor.preHandle(request, response, handler("closed"))).isTrue();

		verifyNoInteractions(accessControlServiceMock);
	}

	@Test
	void aTokenCallerIsRefusedAnOperationThatIsNotOpenToIt() throws Exception {
		final var request = request(true, Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", ERRAND_ID));
		final var handler = handler("closed");

		final var problem = assertThrows(ThrowableProblem.class, () -> interceptor.preHandle(request, response, handler));

		assertThat(problem.getStatus()).isEqualTo(FORBIDDEN);
		assertThat(problem.getDetail()).isEqualTo("This operation is not open to a caller identified by a token");
		verifyNoInteractions(accessControlServiceMock);
	}

	@Test
	void aTokenCallerIsHeldToItsOwnErrandsByAnOpenOperationOnOneErrand() throws Exception {
		final var request = request(true, Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", ERRAND_ID));

		assertThat(interceptor.preHandle(request, response, handler("open"))).isTrue();

		verify(accessControlServiceMock).verifyTokenCallerReach(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID);
	}

	@Test
	void aTokenCallerDoesNotReachAnErrandThatIsNotItsOwn() throws Exception {
		final var request = request(true, Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", ERRAND_ID));
		final var handler = handler("open");
		doThrow(valueOf(NOT_FOUND, "not found")).when(accessControlServiceMock).verifyTokenCallerReach(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID);

		final var problem = assertThrows(ThrowableProblem.class, () -> interceptor.preHandle(request, response, handler));

		assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
	}

	@Test
	void anOpenOperationOnNoErrandIsLeftToDecideForItself() throws Exception {
		assertThat(interceptor.preHandle(request(true, Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE)), response, handler("open"))).isTrue();
		assertThat(interceptor.preHandle(request(true, Map.of("municipalityId", MUNICIPALITY_ID)), response, handler("open"))).isTrue();
		assertThat(interceptor.preHandle(request(true, null), response, handler("open"))).isTrue();

		verifyNoInteractions(accessControlServiceMock);
	}

	@Test
	void whatIsNotAnOperationIsLetThrough() throws Exception {
		assertThat(interceptor.preHandle(request(true, Map.of()), response, new Object())).isTrue();

		verifyNoInteractions(accessControlServiceMock);
	}

	private static MockHttpServletRequest request(final boolean identifiedByToken, final Map<String, String> pathVariables) {
		final var request = new MockHttpServletRequest("GET", "/");
		// A caller named in the header is the same identifier, only not verified
		Identifier.set(Identifier.create().withType(AD_ACCOUNT).withValue("joe01doe").withVerified(identifiedByToken));
		if (pathVariables != null) {
			request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, pathVariables);
		}
		return request;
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
