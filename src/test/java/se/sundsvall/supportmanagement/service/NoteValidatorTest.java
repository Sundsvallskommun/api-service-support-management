package se.sundsvall.supportmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.supportmanagement.integration.db.NoteCategoryRepository;
import se.sundsvall.supportmanagement.integration.db.NoteRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;

@ExtendWith(MockitoExtension.class)
class NoteValidatorTest {

	private static final String NAMESPACE = "namespace";
	private static final String MUNICIPALITY_ID = "2281";

	@Mock
	private NoteCategoryRepository noteCategoryRepositoryMock;

	@Mock
	private NoteRepository noteRepositoryMock;

	@InjectMocks
	private NoteValidator validator;

	@Test
	void aCategoryTheNamespaceHasRegisteredIsAccepted() {

		// Arrange
		when(noteCategoryRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(NAMESPACE, MUNICIPALITY_ID, "PHONE_CALL")).thenReturn(true);

		// Act & Assert
		assertThatNoException().isThrownBy(() -> validator.validateCategory(NAMESPACE, MUNICIPALITY_ID, "PHONE_CALL"));
		verify(noteCategoryRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(NAMESPACE, MUNICIPALITY_ID, "PHONE_CALL");
	}

	@Test
	void aCategoryTheNamespaceHasNotRegisteredIsRejected() {

		// Arrange
		when(noteCategoryRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(NAMESPACE, MUNICIPALITY_ID, "UNKNOWN")).thenReturn(false);

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> validator.validateCategory(NAMESPACE, MUNICIPALITY_ID, "UNKNOWN"));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(problem.getDetail()).isEqualTo("'UNKNOWN' is not a valid note category for namespace 'namespace' and municipality with id '2281'");
	}

	@Test
	void noCategoryIsLeftAlone() {

		// Act & Assert
		assertThatNoException().isThrownBy(() -> validator.validateCategory(NAMESPACE, MUNICIPALITY_ID, null));
		verifyNoInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void anAttachmentNoNoteLinksIsRemovable() {

		// Arrange
		when(noteRepositoryMock.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(NAMESPACE, MUNICIPALITY_ID, "errandId", "attachmentId")).thenReturn(false);

		// Act & Assert
		assertThatNoException().isThrownBy(() -> validator.validateAttachmentRemovable(NAMESPACE, MUNICIPALITY_ID, "errandId", "attachmentId"));
		verify(noteRepositoryMock).existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(NAMESPACE, MUNICIPALITY_ID, "errandId", "attachmentId");
	}

	@Test
	void anAttachmentANoteLinksIsNotRemovable() {

		// Arrange
		when(noteRepositoryMock.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(NAMESPACE, MUNICIPALITY_ID, "errandId", "attachmentId")).thenReturn(true);

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> validator.validateAttachmentRemovable(NAMESPACE, MUNICIPALITY_ID, "errandId", "attachmentId"));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(CONFLICT);
		assertThat(problem.getDetail()).isEqualTo("Attachment with id 'attachmentId' is linked to a note, and cannot be removed from errand with id 'errandId' until the note unlinks it");
	}
}
