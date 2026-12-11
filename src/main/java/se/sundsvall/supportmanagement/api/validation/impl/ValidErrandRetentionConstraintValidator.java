package se.sundsvall.supportmanagement.api.validation.impl;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import se.sundsvall.supportmanagement.api.validation.ValidErrandRetention;
import se.sundsvall.supportmanagement.config.ErrandPurgeProperties;

import static java.util.Objects.isNull;

public class ValidErrandRetentionConstraintValidator implements ConstraintValidator<ValidErrandRetention, Integer> {

	private static final String CUSTOM_ERROR_MESSAGE_TEMPLATE = "must be at least %d days (%s)";

	private final ErrandPurgeProperties properties;

	public ValidErrandRetentionConstraintValidator(final ErrandPurgeProperties properties) {
		this.properties = properties;
	}

	@Override
	public boolean isValid(final Integer retentionInDays, final ConstraintValidatorContext context) {
		if (isNull(retentionInDays)) {
			return true; // No retention means nothing in the namespace is purged
		}

		if (retentionInDays < 1) {
			return true; // Refused by @Min on the field, which is also what the API schema shows, so it is not refused twice
		}

		if (!properties.permitsRetentionInDays(retentionInDays)) {
			useCustomMessageForValidation(context, CUSTOM_ERROR_MESSAGE_TEMPLATE.formatted(properties.minimumRetentionInDays(), properties.minimumAge()));
			return false;
		}

		return true;
	}

	private void useCustomMessageForValidation(final ConstraintValidatorContext constraintContext, final String message) {
		constraintContext.disableDefaultConstraintViolation();
		constraintContext.buildConstraintViolationWithTemplate(message).addConstraintViolation();
	}
}
