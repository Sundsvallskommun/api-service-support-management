package se.sundsvall.supportmanagement.filter;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Puts {@link TokenCallerInterceptor} in front of every operation. It only ever acts on a request whose caller was
 * identified by a verified token, which no request is until {@code dept44.jwt-verification} is configured with a
 * verifier that names the caller. It is kept beside the interceptor and not among the service's other configuration,
 * which the service layer reads and the interceptor in turn reaches into.
 */
@Configuration
class TokenCallerConfig implements WebMvcConfigurer {

	private final TokenCallerInterceptor tokenCallerInterceptor;

	TokenCallerConfig(final TokenCallerInterceptor tokenCallerInterceptor) {
		this.tokenCallerInterceptor = tokenCallerInterceptor;
	}

	@Override
	public void addInterceptors(final InterceptorRegistry registry) {
		registry.addInterceptor(tokenCallerInterceptor);
	}
}
