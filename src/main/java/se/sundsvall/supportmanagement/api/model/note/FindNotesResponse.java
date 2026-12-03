package se.sundsvall.supportmanagement.api.model.note;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;
import se.sundsvall.supportmanagement.api.model.MetaData;

import static io.swagger.v3.oas.annotations.media.Schema.AccessMode.READ_ONLY;

/**
 * A page of the notes of an errand, newest first.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "FindNotesResponse model", accessMode = READ_ONLY)
public class FindNotesResponse {

	@JsonProperty("_meta")
	@Schema(implementation = MetaData.class)
	private MetaData metaData;

	@ArraySchema(schema = @Schema(implementation = Note.class))
	private List<Note> notes;

	public static FindNotesResponse create() {
		return new FindNotesResponse();
	}

	public MetaData getMetaData() {
		return metaData;
	}

	public void setMetaData(final MetaData metaData) {
		this.metaData = metaData;
	}

	public FindNotesResponse withMetaData(final MetaData metaData) {
		this.metaData = metaData;
		return this;
	}

	public List<Note> getNotes() {
		return notes;
	}

	public void setNotes(final List<Note> notes) {
		this.notes = notes;
	}

	public FindNotesResponse withNotes(final List<Note> notes) {
		this.notes = notes;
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
		final FindNotesResponse that = (FindNotesResponse) o;
		return Objects.equals(metaData, that.metaData) && Objects.equals(notes, that.notes);
	}

	@Override
	public int hashCode() {
		return Objects.hash(metaData, notes);
	}

	@Override
	public String toString() {
		return "FindNotesResponse{" +
			"metaData=" + metaData +
			", notes=" + notes +
			'}';
	}
}
