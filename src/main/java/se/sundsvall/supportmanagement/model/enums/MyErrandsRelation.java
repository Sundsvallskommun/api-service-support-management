package se.sundsvall.supportmanagement.model.enums;

import java.util.Arrays;
import java.util.Optional;

/**
 * What ties an errand to the caller asking for their own errands.
 */
public enum MyErrandsRelation {

	/** The errand is assigned to the caller. */
	ASSIGNED("assigned"),

	/** The errand is assigned to a group the caller belongs to, and to no person. */
	GROUP("group"),

	/** The caller reported the errand. */
	REPORTED("reported");

	/** Every value as a request writes it, for the pattern a request parameter is held to. */
	public static final String VALUES_REGEXP = "assigned|group|reported";

	private final String value;

	MyErrandsRelation(final String value) {
		this.value = value;
	}

	public String getValue() {
		return value;
	}

	public static Optional<MyErrandsRelation> fromValue(final String value) {
		return Arrays.stream(values())
			.filter(relation -> relation.value.equals(value))
			.findFirst();
	}
}
