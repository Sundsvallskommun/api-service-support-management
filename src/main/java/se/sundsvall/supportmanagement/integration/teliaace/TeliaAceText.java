package se.sundsvall.supportmanagement.integration.teliaace;

import org.apache.commons.lang3.StringUtils;

/**
 * Text handling for the values sent to Telia ACE.
 */
public final class TeliaAceText {

	/**
	 * Telia ACE rejects a field value longer than this.
	 */
	public static final int MAX_FIELD_LENGTH = 512;

	/**
	 * The longest subject queued for Telia ACE, as the {@code telia_ace_work_item.subject} column holds no more.
	 */
	public static final int MAX_SUBJECT_LENGTH = 255;

	private TeliaAceText() {}

	/**
	 * Makes an email subject fit to show in Telia ACE: control characters such as line breaks become spaces, runs of
	 * whitespace become one space, and the result is trimmed and truncated to {@link #MAX_SUBJECT_LENGTH}.
	 *
	 * @param  subject the email subject, may be null
	 * @return         the sanitized subject, or null if nothing but whitespace is left
	 */
	public static String sanitizeSubject(final String subject) {
		if (subject == null) {
			return null;
		}
		final var sanitized = truncate(StringUtils.normalizeSpace(subject.replaceAll("\\p{Cntrl}", " ")), MAX_SUBJECT_LENGTH);
		return StringUtils.isBlank(sanitized) ? null : sanitized;
	}

	/**
	 * Truncates a text to at most {@code maxLength} chars without splitting a surrogate pair, and strips any
	 * whitespace the cut leaves at the end.
	 *
	 * @param  text      the text to truncate, may be null
	 * @param  maxLength the maximum length, in chars
	 * @return           the truncated text
	 */
	public static String truncate(final String text, final int maxLength) {
		if (text == null || text.length() <= maxLength) {
			return text;
		}
		var end = Math.max(maxLength, 0);
		if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
			end--;
		}
		return StringUtils.stripEnd(text.substring(0, end), null);
	}
}
