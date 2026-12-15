package se.sundsvall.supportmanagement.apptest;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.supportmanagement.Application;
import tools.jackson.databind.JsonNode;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static java.time.temporal.ChronoUnit.MINUTES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static se.sundsvall.supportmanagement.Constants.SENT_BY_HEADER;

/**
 * A caller identified by a token, against the running service.
 * <p>
 * The service is started with a verifier that names the caller, and an identity provider that is a server of this
 * test: it publishes the key the tokens here are signed with, so the service verifies them as it would those of a
 * real one. Every other integration test runs without a verifier, which is how the service behaves until one is
 * configured.
 */
@WireMockAppTestSuite(files = "classpath:/TokenCallerIT/", classes = Application.class)
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-it.sql"
})
class TokenCallerIT extends AbstractAppTest {

	private static final String TOKEN_HEADER = "x-jwt-ad";
	private static final String ISSUER = "https://idp.example";
	private static final String AUDIENCE = "supportmanagement";
	private static final String CLAIM = "preferred_username";
	private static final String KEY_ID = "idp-key";
	private static final KeyPair IDP_KEY = generateKeyPair();
	private static final KeyPair ANOTHER_KEY = generateKeyPair();
	private static final WireMockServer IDENTITY_PROVIDER = new WireMockServer(options().dynamicPort());

	// Assigned to jane11dane and reported by joe01doe, in a namespace without access control
	private static final String ERRAND_OF_JANE_AND_JOE = "147d355f-dc94-4fde-a4cb-9ddd16cb1946";
	// Assigned to and reported by others, in the same namespace
	private static final String ERRAND_OF_OTHERS = "ec677eb3-604c-4935-bff7-f8f0b500c8f4";
	// Reported by rob01rep, in a namespace with access control
	private static final String ACCESS_CONTROLLED_ERRAND = "58c41b44-0b9f-413d-bd46-406d24bf5ca8";

	private static final String MINE = "/2281/errands/mine?relation=";
	private static final String NAMESPACE = "/2281/NAMESPACE-1";
	private static final String NOT_OPEN = "This operation is not open to a caller identified by a token";

	static {
		IDENTITY_PROVIDER.start();
		IDENTITY_PROVIDER.stubFor(get("/keys").willReturn(okJson(new JWKSet(new RSAKey.Builder((RSAPublicKey) IDP_KEY.getPublic()).keyID(KEY_ID).build()).toString())));
	}

	@DynamicPropertySource
	static void jwtVerification(final DynamicPropertyRegistry registry) {
		final var verifier = "dept44.jwt-verification.verifiers.person.";
		registry.add("dept44.jwt-verification.enabled", () -> "true");
		registry.add(verifier + "header-name", () -> TOKEN_HEADER);
		registry.add(verifier + "jwk-set-uris[0]", () -> "http://127.0.0.1:" + IDENTITY_PROVIDER.port() + "/keys");
		registry.add(verifier + "issuer", () -> ISSUER);
		registry.add(verifier + "audiences[0]", () -> AUDIENCE);
		registry.add(verifier + "required", () -> "false");
		registry.add(verifier + "identifier.claim", () -> CLAIM);
	}

	@AfterAll
	static void stopIdentityProvider() {
		IDENTITY_PROVIDER.stop();
	}

	@Test
	void test01_theErrandsAssignedToTheCaller() throws Exception {
		final var page = call(GET, MINE + "assigned", tokenFor("jane11dane"), null, OK);

		assertThat(ids(page)).containsExactly(ERRAND_OF_JANE_AND_JOE);
		assertThat(page.at("/content/0/namespace").asString()).isEqualTo("NAMESPACE-1");
		assertThat(page.at("/content/0/namespaceDisplayName").asString()).isEqualTo("Namespace 1");
	}

	/**
	 * The application calling can not make the caller someone else by naming them: who the token is issued for is who
	 * the answer is for.
	 */
	@Test
	void test02_theTokenGoesBeforeWhoTheCallerIsSaidToBe() throws Exception {
		final var assignedToTheOther = call(GET, MINE + "assigned", null, "ASSIGNED_USER_ID-1; type=adAccount", OK);
		final var page = call(GET, MINE + "assigned", tokenFor("jane11dane"), "ASSIGNED_USER_ID-1; type=adAccount", OK);

		assertThat(ids(assignedToTheOther)).hasSize(2).doesNotContain(ERRAND_OF_JANE_AND_JOE);
		assertThat(ids(page)).containsExactly(ERRAND_OF_JANE_AND_JOE);
	}

	@Test
	void test03_theErrandsReportedByTheCallerInEveryNamespace() throws Exception {
		final var page = call(GET, MINE + "reported", tokenFor("joe01doe"), null, OK);

		assertThat(ids(page)).containsExactlyInAnyOrder(ERRAND_OF_JANE_AND_JOE, "aa000000-0000-0000-0000-0000000000a1", "aa000000-0000-0000-0000-0000000000a2");
		assertThat(page.at("/content").valueStream().map(errand -> errand.at("/namespace").asString())).containsOnly("NAMESPACE-1", "PROCESS-NAMESPACE");
	}

	@Test
	void test04_anErrandIsReadByThePersonItIsAssignedToAndThePersonWhoReportedIt() throws Exception {
		final var path = NAMESPACE + "/errands/" + ERRAND_OF_JANE_AND_JOE;

		assertThat(call(GET, path, tokenFor("jane11dane"), null, OK).at("/id").asString()).isEqualTo(ERRAND_OF_JANE_AND_JOE);
		assertThat(call(GET, path, tokenFor("joe01doe"), null, OK).at("/id").asString()).isEqualTo(ERRAND_OF_JANE_AND_JOE);
	}

	/**
	 * The namespace has no access control, so a caller named by an application reads the errand. A token is not let
	 * further than to the caller's own errands, and can not tell an errand of someone else from one that does not
	 * exist.
	 */
	@Test
	void test05_anErrandOfSomeoneElseDoesNotExistToTheCaller() throws Exception {
		final var path = NAMESPACE + "/errands/" + ERRAND_OF_OTHERS;

		assertThat(call(GET, path, null, "joe01doe; type=adAccount", OK).at("/id").asString()).isEqualTo(ERRAND_OF_OTHERS);

		final var ofSomeoneElse = call(GET, path, tokenFor("joe01doe"), null, NOT_FOUND);
		final var missing = call(GET, NAMESPACE + "/errands/00000000-0000-0000-0000-000000000000", tokenFor("joe01doe"), null, NOT_FOUND);
		assertThat(ofSomeoneElse.at("/title").asString()).isEqualTo(missing.at("/title").asString());
		assertThat(ofSomeoneElse.at("/detail").asString().replace(ERRAND_OF_OTHERS, "")).isEqualTo(missing.at("/detail").asString().replace("00000000-0000-0000-0000-000000000000", ""));
	}

	@Test
	void test06_theListingOfANamespaceIsNotOpenToTheCaller() throws Exception {
		assertThat(call(GET, NAMESPACE + "/errands", tokenFor("joe01doe"), null, FORBIDDEN).at("/detail").asString()).isEqualTo(NOT_OPEN);

		// As before for a caller named by an application, with the verifier in place
		assertThat(ids(call(GET, NAMESPACE + "/errands", null, "joe01doe; type=adAccount", OK))).contains(ERRAND_OF_JANE_AND_JOE, ERRAND_OF_OTHERS);
	}

	@Test
	void test07_theCallerCanNotChangeEvenAnErrandOfTheirOwn() throws Exception {
		final var path = NAMESPACE + "/errands/" + ERRAND_OF_JANE_AND_JOE;

		assertThat(call(DELETE, path, tokenFor("joe01doe"), null, FORBIDDEN).at("/detail").asString()).isEqualTo(NOT_OPEN);
		assertThat(call(GET, path, tokenFor("joe01doe"), null, OK).at("/id").asString()).isEqualTo(ERRAND_OF_JANE_AND_JOE);
	}

	@Test
	void test08_theMetadataOfANamespaceIsOpenToTheCaller() throws Exception {
		final var metadata = call(GET, NAMESPACE + "/metadata", tokenFor("joe01doe"), null, OK);

		assertThat(metadata.at("/statuses").isArray()).isTrue();
	}

	/**
	 * A token that does not verify is refused, also where the request would have been served without one: a caller
	 * that sends a token is never let in on what the application says instead.
	 */
	@Test
	void test09_aTokenThatDoesNotVerifyIsRefused() throws Exception {
		final var sentBy = "jane11dane; type=adAccount";
		final var expired = token(IDP_KEY, Instant.now().minus(15, MINUTES), claims -> claims.issuer(ISSUER).audience(AUDIENCE).claim(CLAIM, "jane11dane"));
		final var forAnotherService = token(IDP_KEY, inFiveMinutes(), claims -> claims.issuer(ISSUER).audience("another-service").claim(CLAIM, "jane11dane"));
		final var fromAnotherIssuer = token(IDP_KEY, inFiveMinutes(), claims -> claims.issuer("https://another-idp.example").audience(AUDIENCE).claim(CLAIM, "jane11dane"));
		final var signedBySomeoneElse = token(ANOTHER_KEY, inFiveMinutes(), claims -> claims.issuer(ISSUER).audience(AUDIENCE).claim(CLAIM, "jane11dane"));
		final var namingNoOne = token(IDP_KEY, inFiveMinutes(), claims -> claims.issuer(ISSUER).audience(AUDIENCE).subject("f1b2c3d4"));

		for (final var token : List.of(expired, forAnotherService, fromAnotherIssuer, signedBySomeoneElse, namingNoOne, "not-a-token")) {
			assertThat(call(GET, MINE + "assigned", token, sentBy, UNAUTHORIZED).at("/status").asInt()).isEqualTo(401);
		}

		assertThat(ids(call(GET, MINE + "assigned", null, sentBy, OK))).containsExactly(ERRAND_OF_JANE_AND_JOE);
	}

	/**
	 * Where a namespace has access control, its rules decide for a caller identified by a token as for any other: the
	 * person who reported an errand reads it.
	 */
	@Test
	void test10_inANamespaceWithAccessControlItsRulesDecideForTheReporter() throws Exception {
		final var errand = call(GET, "/2506/NAMESPACE-2506/errands/" + ACCESS_CONTROLLED_ERRAND, tokenFor("rob01rep"), null, OK);

		assertThat(errand.at("/id").asString()).isEqualTo(ACCESS_CONTROLLED_ERRAND);
	}

	/**
	 * A caller without a grant is refused by the namespace in the words it has for any caller without one.
	 */
	@Test
	void test11_inANamespaceWithAccessControlItsRulesDecideForACallerWithoutAGrant() throws Exception {
		final var refused = call(GET, "/2506/NAMESPACE-2506/errands/" + ACCESS_CONTROLLED_ERRAND, tokenFor("nob01ody"), null, FORBIDDEN);

		assertThat(refused.at("/detail").asString()).isEqualTo("Errand not accessible by user 'nob01ody'");
	}

	private JsonNode call(final HttpMethod method, final String path, final String token, final String sentBy, final HttpStatus expectedStatus) throws Exception {
		final var call = setupCall()
			.withServicePath(path)
			.withHttpMethod(method)
			.withExpectedResponseStatus(expectedStatus);
		if (token != null) {
			call.withHeader(TOKEN_HEADER, token);
		}
		if (sentBy != null) {
			call.withHeader(SENT_BY_HEADER, sentBy);
		}
		return call.sendRequestAndVerifyResponse().getResponseBody(JsonNode.class);
	}

	private static List<String> ids(final JsonNode page) {
		return StreamSupport.stream(page.at("/content").spliterator(), false)
			.map(errand -> errand.at("/id").asString())
			.toList();
	}

	private static String tokenFor(final String adAccount) {
		return token(IDP_KEY, inFiveMinutes(), claims -> claims.issuer(ISSUER).audience(AUDIENCE).subject("f1b2c3d4").claim(CLAIM, adAccount));
	}

	private static Instant inFiveMinutes() {
		return Instant.now().plus(5, MINUTES);
	}

	private static String token(final KeyPair key, final Instant expiresAt, final Consumer<JWTClaimsSet.Builder> claims) {
		try {
			final var header = new JWSHeader.Builder(JWSAlgorithm.RS256).type(JOSEObjectType.JWT).keyID(KEY_ID).build();
			final var builder = new JWTClaimsSet.Builder()
				.issueTime(Date.from(expiresAt.minus(5, MINUTES)))
				.expirationTime(Date.from(expiresAt));
			claims.accept(builder);
			final var jwt = new SignedJWT(header, builder.build());
			jwt.sign(new RSASSASigner((RSAPrivateKey) key.getPrivate()));
			return jwt.serialize();
		} catch (final Exception e) {
			throw new IllegalStateException(e);
		}
	}

	private static KeyPair generateKeyPair() {
		try {
			final var generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		} catch (final Exception e) {
			throw new IllegalStateException(e);
		}
	}
}
