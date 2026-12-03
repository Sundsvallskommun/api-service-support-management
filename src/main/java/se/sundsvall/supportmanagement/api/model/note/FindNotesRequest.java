package se.sundsvall.supportmanagement.api.model.note;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Objects;
import se.sundsvall.dept44.common.validators.annotation.ValidUuid;

import static java.lang.Integer.parseInt;

/**
 * The page of notes asked for, and the values the notes are narrowed to. A value left out does not narrow the notes.
 */
@Schema(description = "FindNotesRequest model")
public class FindNotesRequest {

	private static final String DEFAULT_PAGE = "1";
	private static final String DEFAULT_LIMIT = "100";

	@Schema(description = "Page number", examples = DEFAULT_PAGE, minimum = "1", defaultValue = DEFAULT_PAGE)
	@Min(1)
	private int page = parseInt(DEFAULT_PAGE);

	@Schema(description = "Result size per page", examples = DEFAULT_LIMIT, minimum = "1", maximum = "1000", defaultValue = DEFAULT_LIMIT)
	@Min(1)
	@Max(1000)
	private int limit = parseInt(DEFAULT_LIMIT);

	@Schema(description = "Role of the author", examples = "FIRST_LINE_SUPPORT")
	private String role;

	@Schema(description = "Party id (e.g. a personId or an organizationId)", examples = "81471222-5798-11e9-ae24-57fa13b361e1")
	@ValidUuid(nullable = true)
	private String partyId;

	@Schema(description = "Category of the note", examples = "PHONE_CALL")
	private String category;

	public static FindNotesRequest create() {
		return new FindNotesRequest();
	}

	public int getPage() {
		return page;
	}

	public void setPage(final int page) {
		this.page = page;
	}

	public FindNotesRequest withPage(final int page) {
		this.page = page;
		return this;
	}

	public int getLimit() {
		return limit;
	}

	public void setLimit(final int limit) {
		this.limit = limit;
	}

	public FindNotesRequest withLimit(final int limit) {
		this.limit = limit;
		return this;
	}

	public String getRole() {
		return role;
	}

	public void setRole(final String role) {
		this.role = role;
	}

	public FindNotesRequest withRole(final String role) {
		this.role = role;
		return this;
	}

	public String getPartyId() {
		return partyId;
	}

	public void setPartyId(final String partyId) {
		this.partyId = partyId;
	}

	public FindNotesRequest withPartyId(final String partyId) {
		this.partyId = partyId;
		return this;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(final String category) {
		this.category = category;
	}

	public FindNotesRequest withCategory(final String category) {
		this.category = category;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (this == o) {
			return true;
		}
		if ((o == null) || (getClass() != o.getClass())) {
			return false;
		}
		final FindNotesRequest that = (FindNotesRequest) o;
		return (page == that.page)
			&& (limit == that.limit)
			&& Objects.equals(role, that.role)
			&& Objects.equals(partyId, that.partyId)
			&& Objects.equals(category, that.category);
	}

	@Override
	public int hashCode() {
		return Objects.hash(page, limit, role, partyId, category);
	}

	@Override
	public String toString() {
		return "FindNotesRequest{" +
			"page=" + page +
			", limit=" + limit +
			", role='" + role + '\'' +
			", partyId='" + partyId + '\'' +
			", category='" + category + '\'' +
			'}';
	}
}
