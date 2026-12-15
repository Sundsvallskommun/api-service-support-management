package se.sundsvall.supportmanagement.filter;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks an operation a caller identified by a verified token may reach. Every other operation refuses such a caller,
 * see {@link TokenCallerInterceptor}.
 * <p>
 * Before an operation is marked, make sure it holds the caller to what they may see: by the access control of the
 * namespace where that is on, and to their own errands where it is not. An operation on one errand is held to the
 * latter by the interceptor, as long as its path names the errand {@code errandId}.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OpenToTokenCaller {
}
