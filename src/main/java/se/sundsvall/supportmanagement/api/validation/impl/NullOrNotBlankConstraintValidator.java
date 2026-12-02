package se.sundsvall.supportmanagement.api.validation.impl;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import se.sundsvall.supportmanagement.api.validation.NullOrNotBlank;

import static java.util.Objects.isNull;

public class NullOrNotBlankConstraintValidator implements ConstraintValidator<NullOrNotBlank, String> {

	@Override
	public boolean isValid(final String value, final ConstraintValidatorContext context) {
		return isNull(value) || !value.isBlank();
	}
}
