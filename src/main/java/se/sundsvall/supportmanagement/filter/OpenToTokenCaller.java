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
 * namespace where that is on, and to their own errands where it is not. Both hold for an operation that reads the
 * errand through {@link se.sundsvall.supportmanagement.service.AccessControlService}, whose specification says which
 * errands the caller reaches.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OpenToTokenCaller {
}
