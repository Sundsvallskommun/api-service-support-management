package se.sundsvall.supportmanagement.api.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import se.sundsvall.supportmanagement.api.validation.impl.ValidErrandRetentionConstraintValidator;

/**
 * Guards the number of days an errand is kept before it is purged against being set too short: a retention shorter
 * than the configured minimum age is refused, so that a mistyped value cannot empty a namespace.
 */
@Documented
@Target({
	ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.PARAMETER, ElementType.TYPE_USE
})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidErrandRetentionConstraintValidator.class)
public @interface ValidErrandRetention {
	String message() default "is too short to be used as the retention of errands";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
