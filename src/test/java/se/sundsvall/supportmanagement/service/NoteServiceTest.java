package se.sundsvall.supportmanagement.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.supportmanagement.api.model.attachment.ErrandAttachment;
import se.sundsvall.supportmanagement.api.model.note.FindNotesRequest;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.api.model.note.NoteParticipant;
import se.sundsvall.supportmanagement.api.model.revision.Revision;
import se.sundsvall.supportmanagement.integration.db.NoteRepository;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteParticipantEmbeddable;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.service.model.RevisionResult;

import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.LR;
import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.RW;
import static generated.se.sundsvall.eventlog.EventType.CREATE;
import static generated.se.sundsvall.eventlog.EventType.DELETE;
import static generated.se.sundsvall.eventlog.EventType.UPDATE;
import static java.time.OffsetDateTime.now;
import static java.time.temporal.ChronoUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.PRECONDITION_FAILED;
import static se.sundsvall.dept44.support.Identifier.Type.AD_ACCOUNT;
import static se.sundsvall.supportmanagement.integration.db.NoteRepository.NEWEST_FIRST;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

	private static final String NAMESPACE = "namespace";
	private static final String MUNICIPALITY_ID = "2281";
	private static final String ERRAND_ID = "b82bd8ac-1507-4d9a-958d-369261eecc15";
	private static final String NOTE_ID = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
	private static final String ATTACHMENT_ID = "a5000000-0000-0000-0000-000000000001";
	private static final String IF_MATCH = "\"3\"";
	private static final String USER = "jo12doe";
	private static final String MISSING_CALLER = "A note can only be written by a caller named in the 'X-Sent-By' header";
	private static final Revision FIRST_REVISION = Revision.create().withId("first-revision").withVersion(0);
	private static final Revision SECOND_REVISION = Revision.create().withId("second-revision").withVersion(1);

	@Mock
	private NoteRepository noteRepositoryMock;

	@Mock
	private NoteValidator noteValidatorMock;

	@Mock
	private AccessControlService accessControlServiceMock;

	@Mock
	private RevisionService revisionServiceMock;

	@Mock
	private EventService eventServiceMock;

	@Mock
	private ArtefactAttachmentService artefactAttachmentServiceMock;

	@Captor
	private ArgumentCaptor<NoteEntity> noteEntityCaptor;

	@Captor
	private ArgumentCaptor<Pageable> pageableCaptor;

	@InjectMocks
	private NoteService service;

	@BeforeEach
	@AfterEach
	void clearIdentifier() {
		Identifier.remove();
	}

	private static void callerIs(final String value) {
		Identifier.set(Identifier.create().withType(AD_ACCOUNT).withValue(value));
	}

	private static NoteEntity storedNote() {
		return NoteEntity.create()
			.withId(NOTE_ID)
			.withNamespace(NAMESPACE)
			.withMunicipalityId(MUNICIPALITY_ID)
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("subject")
			.withBody("body")
			.withCategory("MEETING")
			.withParticipants(new ArrayList<>(List.of(NoteParticipantEmbeddable.create().withName("Kim"))))
			.withAttachments(new ArrayList<>())
			.withCreatedBy("creator")
			.withVersion(3L);
	}

	private NoteEntity mockNote() {
		final var entity = storedNote();
		when(noteRepositoryMock.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID)).thenReturn(Optional.of(entity));
		return entity;
	}

	private ErrandEntity mockErrand() {
		final var errandEntity = ErrandEntity.create().withId(ERRAND_ID);
		when(accessControlServiceMock.getErrand(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), anyBoolean(), any(), any())).thenReturn(errandEntity);
		return errandEntity;
	}

	@Test
	void createNote() {

		// Arrange
		callerIs(USER);
		final var errandEntity = mockErrand();
		final var note = Note.create()
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("subject")
			.withBody("body")
			.withCategory("PHONE_CALL")
			.withParticipants(List.of(NoteParticipant.create().withName("Kim")));
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.<NoteEntity>getArgument(0).withId(NOTE_ID));
		when(revisionServiceMock.createNoteRevision(any())).thenReturn(new RevisionResult(null, FIRST_REVISION));

		// Act
		final var result = service.createNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, note);

		// Assert
		assertThat(result).isEqualTo(NOTE_ID);

		final var inOrder = inOrder(accessControlServiceMock, noteValidatorMock, noteRepositoryMock, revisionServiceMock, eventServiceMock);
		inOrder.verify(accessControlServiceMock).getErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, true, ProtectedResource.NOTE, RW);
		inOrder.verify(noteValidatorMock).validateCategory(NAMESPACE, MUNICIPALITY_ID, "PHONE_CALL");
		inOrder.verify(noteRepositoryMock).saveAndFlush(noteEntityCaptor.capture());
		inOrder.verify(revisionServiceMock).createNoteRevision(same(noteEntityCaptor.getValue()));
		inOrder.verify(eventServiceMock).createErrandNoteEvent(CREATE, "Ärendenotering har skapats.", ERRAND_ID, errandEntity, NOTE_ID, FIRST_REVISION, null);
		assertThat(noteEntityCaptor.getValue()).satisfies(saved -> {
			assertThat(saved.getErrandEntity()).isSameAs(errandEntity);
			assertThat(saved.getNamespace()).isEqualTo(NAMESPACE);
			assertThat(saved.getMunicipalityId()).isEqualTo(MUNICIPALITY_ID);
			assertThat(saved.getCreatedBy()).isEqualTo(USER);
			assertThat(saved.getModifiedBy()).isNull();
			assertThat(saved.getRole()).isEqualTo("FIRST_LINE_SUPPORT");
			assertThat(saved.getCategory()).isEqualTo("PHONE_CALL");
			assertThat(saved.getParticipants()).containsExactly(NoteParticipantEmbeddable.create().withName("Kim"));
		});
	}

	/**
	 * A write that names no caller is refused before the errand is so much as read.
	 */
	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = " ")
	void createNoteWithoutCaller(final String caller) {

		// Arrange
		if (caller != null) {
			callerIs(caller);
		}

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.createNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, Note.create()));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(problem.getDetail()).isEqualTo(MISSING_CALLER);
		verifyNoInteractions(accessControlServiceMock, noteValidatorMock, noteRepositoryMock);
	}

	@Test
	void createNoteWithACategoryTheNamespaceHasNotRegistered() {

		// Arrange
		callerIs(USER);
		mockErrand();
		doThrow(Problem.valueOf(BAD_REQUEST, "not a valid note category")).when(noteValidatorMock).validateCategory(NAMESPACE, MUNICIPALITY_ID, "UNKNOWN");

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.createNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, Note.create().withCategory("UNKNOWN")));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		verifyNoInteractions(noteRepositoryMock, revisionServiceMock, eventServiceMock);
	}

	/**
	 * An event that cannot be written leaves the note created.
	 */
	@Test
	void createNoteWhenTheEventCannotBeWritten() {

		// Arrange
		callerIs(USER);
		mockErrand();
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.<NoteEntity>getArgument(0).withId(NOTE_ID));
		when(revisionServiceMock.createNoteRevision(any())).thenReturn(new RevisionResult(null, FIRST_REVISION));
		doThrow(new IllegalStateException("eventlog is down")).when(eventServiceMock).createErrandNoteEvent(any(), any(), any(), any(), any(), any(), any());

		// Act
		final var result = service.createNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, Note.create().withSubject("subject").withBody("body"));

		// Assert
		assertThat(result).isEqualTo(NOTE_ID);
		verify(revisionServiceMock).createNoteRevision(any());
	}

	/**
	 * A read asks whether the errand may be read and nothing more. It neither locks the errand nor needs a caller.
	 */
	@Test
	void readNote() {

		// Arrange
		mockNote();

		// Act
		final var result = service.readNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID);

		// Assert
		assertThat(result.getId()).isEqualTo(NOTE_ID);
		assertThat(result.getVersion()).isEqualTo(3L);
		verify(accessControlServiceMock).verifyExistingErrandAndAuthorization(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, ProtectedResource.NOTE, LR);
		verifyNoMoreInteractions(accessControlServiceMock);
	}

	@Test
	void readNoteThatIsNotFound() {

		// Arrange
		when(noteRepositoryMock.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID)).thenReturn(Optional.empty());

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.readNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(problem.getDetail()).isEqualTo("A note with id '%s' could not be found in errand with id '%s'".formatted(NOTE_ID, ERRAND_ID));
	}

	@Test
	@SuppressWarnings("unchecked")
	void findNotes() {

		// Arrange
		final var request = FindNotesRequest.create().withPage(2).withLimit(10).withRole("FIRST_LINE_SUPPORT");
		when(noteRepositoryMock.findAll(any(Specification.class), any(Pageable.class)))
			.thenAnswer(invocation -> new PageImpl<>(List.of(storedNote()), invocation.getArgument(1), 11));

		// Act
		final var result = service.findNotes(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, request);

		// Assert
		verify(accessControlServiceMock).verifyExistingErrandAndAuthorization(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, ProtectedResource.NOTE, LR);
		verify(noteRepositoryMock).findAll(any(Specification.class), pageableCaptor.capture());
		assertThat(pageableCaptor.getValue()).satisfies(pageable -> {
			assertThat(pageable.getPageNumber()).as("pages are counted from 1 in the API and from 0 in Spring Data").isOne();
			assertThat(pageable.getPageSize()).isEqualTo(10);
			assertThat(pageable.getSort()).isEqualTo(NEWEST_FIRST);
		});
		assertThat(result.getNotes()).extracting(Note::getId).containsExactly(NOTE_ID);
	}

	/**
	 * A page whose offset does not fit an int is answered with no notes and the number of notes there are, without asking
	 * the database for the page.
	 */
	@Test
	@SuppressWarnings("unchecked")
	void findNotesOnAPageTooFarOutToAskFor() {

		// Arrange
		final var request = FindNotesRequest.create().withPage(Integer.MAX_VALUE).withLimit(1000);
		when(noteRepositoryMock.count(any(Specification.class))).thenReturn(3L);

		// Act
		final var result = service.findNotes(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, request);

		// Assert
		verify(noteRepositoryMock, never()).findAll(any(Specification.class), any(Pageable.class));
		assertThat(result.getNotes()).isEmpty();
		assertThat(result.getMetaData()).satisfies(metaData -> {
			assertThat(metaData.getPage()).isEqualTo(Integer.MAX_VALUE);
			assertThat(metaData.getLimit()).isEqualTo(1000);
			assertThat(metaData.getCount()).isZero();
			assertThat(metaData.getTotalRecords()).isEqualTo(3);
			assertThat(metaData.getTotalPages()).isOne();
		});
	}

	/**
	 * The largest page whose offset still fits an int is asked of the database.
	 */
	@Test
	@SuppressWarnings("unchecked")
	void findNotesOnTheLastPageThatCanBeAskedFor() {

		// Arrange
		final var request = FindNotesRequest.create().withPage((Integer.MAX_VALUE / 1000) + 1).withLimit(1000);
		when(noteRepositoryMock.findAll(any(Specification.class), any(Pageable.class)))
			.thenAnswer(invocation -> new PageImpl<NoteEntity>(List.of(), invocation.getArgument(1), 3));

		// Act
		service.findNotes(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, request);

		// Assert
		verify(noteRepositoryMock).findAll(any(Specification.class), pageableCaptor.capture());
		assertThat(pageableCaptor.getValue().getOffset()).isLessThanOrEqualTo(Integer.MAX_VALUE);
		verify(noteRepositoryMock, never()).count(any(Specification.class));
	}

	@Test
	void updateNote() {

		// Arrange
		callerIs(USER);
		final var errandEntity = mockErrand();
		final var entity = mockNote();
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.<NoteEntity>getArgument(0).withVersion(4L));
		when(revisionServiceMock.createNoteRevision(any())).thenReturn(new RevisionResult(FIRST_REVISION, SECOND_REVISION));

		// Act
		final var result = service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, IF_MATCH, Note.create().withSubject("new subject").withCategory("GENERAL"));

		// Assert
		verify(accessControlServiceMock).getErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, true, ProtectedResource.NOTE, RW);
		verify(noteValidatorMock).validateCategory(NAMESPACE, MUNICIPALITY_ID, "GENERAL");
		final var inOrder = inOrder(noteRepositoryMock, revisionServiceMock, eventServiceMock);
		inOrder.verify(noteRepositoryMock).saveAndFlush(same(entity));
		inOrder.verify(revisionServiceMock).createNoteRevision(same(entity));
		inOrder.verify(eventServiceMock).createErrandNoteEvent(UPDATE, "Ärendenotering har uppdaterats.", ERRAND_ID, errandEntity, NOTE_ID, SECOND_REVISION, FIRST_REVISION);
		assertThat(entity.getSubject()).isEqualTo("new subject");
		assertThat(entity.getCategory()).isEqualTo("GENERAL");
		assertThat(entity.getModifiedBy()).isEqualTo(USER);
		assertThat(entity.getModified()).isCloseTo(now(), within(1, SECONDS));
		assertThat(entity.getCreatedBy()).isEqualTo("creator");
		assertThat(result.getSubject()).isEqualTo("new subject");
		assertThat(result.getVersion()).isEqualTo(4L);
	}

	/**
	 * A change to the participants alone is a change to the note.
	 */
	@Test
	void updateNoteParticipantsOnly() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create().withParticipants(List.of()));

		// Assert
		assertThat(entity.getParticipants()).isEmpty();
		assertThat(entity.getModifiedBy()).isEqualTo(USER);
		assertThat(entity.getModified()).isNotNull();
	}

	/**
	 * A patch that carries the values the note already holds leaves the note as it stands: no modifier, no modified time,
	 * and nothing for the flush to write. The category the note holds is not checked against the namespace.
	 */
	@Test
	void updateNoteWithoutChanges() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		final var participants = entity.getParticipants();
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, IF_MATCH,
			Note.create().withSubject("subject").withBody("body").withCategory("MEETING").withParticipants(List.of(NoteParticipant.create().withName("Kim"))));

		// Assert
		assertThat(entity).usingRecursiveComparison().isEqualTo(storedNote());
		assertThat(entity.getParticipants()).isSameAs(participants);
		verifyNoInteractions(noteValidatorMock, revisionServiceMock, eventServiceMock);
	}

	/**
	 * The first change of a note without revisions writes revision 0, and its event has no previous revision.
	 */
	@Test
	void updateNoteWithoutRevisions() {

		// Arrange
		callerIs(USER);
		final var errandEntity = mockErrand();
		mockNote();
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(revisionServiceMock.createNoteRevision(any())).thenReturn(new RevisionResult(null, FIRST_REVISION));

		// Act
		service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create().withBody("new body"));

		// Assert
		verify(eventServiceMock).createErrandNoteEvent(UPDATE, "Ärendenotering har uppdaterats.", ERRAND_ID, errandEntity, NOTE_ID, FIRST_REVISION, null);
	}

	/**
	 * A change that gives no new revision gives no event.
	 */
	@Test
	void updateNoteThatGivesNoNewRevision() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create().withBody("new body"));

		// Assert
		verify(revisionServiceMock).createNoteRevision(same(entity));
		verifyNoInteractions(eventServiceMock);
	}

	/**
	 * An event that cannot be written leaves the change to the note as it was made.
	 */
	@Test
	void updateNoteWhenTheEventCannotBeWritten() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(revisionServiceMock.createNoteRevision(any())).thenReturn(new RevisionResult(FIRST_REVISION, SECOND_REVISION));
		doThrow(new IllegalStateException("eventlog is down")).when(eventServiceMock).createErrandNoteEvent(any(), any(), any(), any(), any(), any(), any());

		// Act
		final var result = service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create().withBody("new body"));

		// Assert
		assertThat(result.getBody()).isEqualTo("new body");
		verify(noteRepositoryMock).saveAndFlush(same(entity));
	}

	@Test
	void updateNoteWithStaleIfMatch() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class,
			() -> service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, "\"2\"", Note.create().withSubject("new subject")));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(PRECONDITION_FAILED);
		assertThat(entity).usingRecursiveComparison().isEqualTo(storedNote());
		verifyNoInteractions(noteValidatorMock, revisionServiceMock, eventServiceMock);
		verify(noteRepositoryMock, never()).saveAndFlush(any());
	}

	@Test
	void updateNoteWithACategoryTheNamespaceHasNotRegistered() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		doThrow(Problem.valueOf(BAD_REQUEST, "not a valid note category")).when(noteValidatorMock).validateCategory(NAMESPACE, MUNICIPALITY_ID, "UNKNOWN");

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class,
			() -> service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create().withSubject("new subject").withCategory("UNKNOWN")));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(entity).usingRecursiveComparison().isEqualTo(storedNote());
		verify(noteRepositoryMock, never()).saveAndFlush(any());
	}

	/**
	 * An empty category removes the category of the note, without being checked against the namespace.
	 */
	@Test
	void updateNoteRemovingTheCategory() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		final var result = service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, IF_MATCH, Note.create().withCategory(""));

		// Assert
		verify(noteRepositoryMock).saveAndFlush(same(entity));
		assertThat(entity.getCategory()).isNull();
		assertThat(entity.getModifiedBy()).isEqualTo(USER);
		assertThat(entity.getModified()).isCloseTo(now(), within(1, SECONDS));
		assertThat(result.getCategory()).isNull();
		verifyNoInteractions(noteValidatorMock);
	}

	/**
	 * An empty category on a note without a category leaves the note as it stands.
	 */
	@Test
	void updateNoteRemovingACategoryTheNoteDoesNotHave() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote().withCategory(null);
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, IF_MATCH, Note.create().withCategory(""));

		// Assert
		assertThat(entity).usingRecursiveComparison().isEqualTo(storedNote().withCategory(null));
		verifyNoInteractions(noteValidatorMock);
	}

	/**
	 * Only an empty category removes the category. A category of blanks is checked against the namespace like any other.
	 */
	@Test
	void updateNoteWithABlankCategory() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		doThrow(Problem.valueOf(BAD_REQUEST, "not a valid note category")).when(noteValidatorMock).validateCategory(NAMESPACE, MUNICIPALITY_ID, " ");

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class,
			() -> service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create().withCategory(" ")));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(entity).usingRecursiveComparison().isEqualTo(storedNote());
		verify(noteRepositoryMock, never()).saveAndFlush(any());
	}

	@Test
	void updateNoteThatIsNotFound() {

		// Arrange
		callerIs(USER);
		mockErrand();
		when(noteRepositoryMock.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID)).thenReturn(Optional.empty());

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create()));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
		verify(noteRepositoryMock, never()).saveAndFlush(any());
	}

	@Test
	void updateNoteWithoutCaller() {

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create()));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(problem.getDetail()).isEqualTo(MISSING_CALLER);
		verifyNoInteractions(accessControlServiceMock, noteValidatorMock, noteRepositoryMock);
	}

	@Test
	void deleteNote() {

		// Arrange
		callerIs(USER);
		final var errandEntity = mockErrand();
		final var entity = mockNote();
		when(revisionServiceMock.getLatestNoteRevision(any())).thenReturn(SECOND_REVISION);

		// Act
		service.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, IF_MATCH);

		// Assert
		verify(accessControlServiceMock).getErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, true, ProtectedResource.NOTE, RW);
		final var inOrder = inOrder(revisionServiceMock, eventServiceMock, noteRepositoryMock);
		inOrder.verify(revisionServiceMock).getLatestNoteRevision(same(entity));
		inOrder.verify(noteRepositoryMock).delete(same(entity));
		inOrder.verify(revisionServiceMock).deleteNoteRevisions(NAMESPACE, MUNICIPALITY_ID, NOTE_ID);
		inOrder.verify(eventServiceMock).createErrandNoteEvent(DELETE, "Ärendenotering har raderats.", ERRAND_ID, errandEntity, NOTE_ID, SECOND_REVISION, null);
	}

	/**
	 * A note that cannot be removed gets no event of its deletion.
	 */
	@Test
	void deleteNoteThatCannotBeRemoved() {

		// Arrange
		callerIs(USER);
		mockErrand();
		mockNote();
		when(revisionServiceMock.getLatestNoteRevision(any())).thenReturn(SECOND_REVISION);
		doThrow(new IllegalStateException("the revisions could not be removed")).when(revisionServiceMock).deleteNoteRevisions(NAMESPACE, MUNICIPALITY_ID, NOTE_ID);

		// Act
		final var exception = catchThrowableOfType(IllegalStateException.class, () -> service.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null));

		// Assert
		assertThat(exception).hasMessage("the revisions could not be removed");
		verifyNoInteractions(eventServiceMock);
	}

	/**
	 * A note without revisions is deleted with an event that points at no revision.
	 */
	@Test
	void deleteNoteWithoutRevisions() {

		// Arrange
		callerIs(USER);
		final var errandEntity = mockErrand();
		final var entity = mockNote();

		// Act
		service.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null);

		// Assert
		verify(eventServiceMock).createErrandNoteEvent(DELETE, "Ärendenotering har raderats.", ERRAND_ID, errandEntity, NOTE_ID, null, null);
		verify(noteRepositoryMock).delete(same(entity));
		verify(revisionServiceMock).deleteNoteRevisions(NAMESPACE, MUNICIPALITY_ID, NOTE_ID);
	}

	/**
	 * An event that cannot be written leaves the deletion to go through.
	 */
	@Test
	void deleteNoteWhenTheEventCannotBeWritten() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		doThrow(new IllegalStateException("eventlog is down")).when(eventServiceMock).createErrandNoteEvent(any(), any(), any(), any(), any(), any(), any());

		// Act
		service.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null);

		// Assert
		verify(noteRepositoryMock).delete(same(entity));
		verify(revisionServiceMock).deleteNoteRevisions(NAMESPACE, MUNICIPALITY_ID, NOTE_ID);
	}

	@Test
	void deleteNoteWithoutIfMatch() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();

		// Act
		service.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null);

		// Assert
		verify(noteRepositoryMock).delete(same(entity));
	}

	@Test
	void deleteNoteWithStaleIfMatch() {

		// Arrange
		callerIs(USER);
		mockErrand();
		mockNote();

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, "\"2\""));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(PRECONDITION_FAILED);
		verify(noteRepositoryMock, never()).delete(any(NoteEntity.class));
		verifyNoInteractions(revisionServiceMock, eventServiceMock);
	}

	@Test
	void deleteNoteThatIsNotFound() {

		// Arrange
		callerIs(USER);
		mockErrand();
		when(noteRepositoryMock.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID)).thenReturn(Optional.empty());

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
		verify(noteRepositoryMock, never()).delete(any(NoteEntity.class));
	}

	@Test
	void deleteNoteWithoutCaller() {

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		verifyNoInteractions(accessControlServiceMock, noteRepositoryMock);
	}

	/**
	 * The file is stored and linked through the note's own list of attachments, which a note without attachments is given,
	 * and the link is written as a change of the note.
	 */
	@Test
	void createNoteAttachment() {

		// Arrange
		callerIs(USER);
		final var errandEntity = mockErrand();
		final var entity = mockNote();
		final var file = new MockMultipartFile("attachment", "yttrande.txt", "text/plain", "content".getBytes());
		when(artefactAttachmentServiceMock.uploadAndLink(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), same(file), any())).thenAnswer(invocation -> {
			invocation.<List<AttachmentEntity>>getArgument(4).add(AttachmentEntity.create().withId(ATTACHMENT_ID));
			return ATTACHMENT_ID;
		});
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(revisionServiceMock.createNoteRevision(any())).thenReturn(new RevisionResult(FIRST_REVISION, SECOND_REVISION));

		// Act
		final var result = service.createNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, file);

		// Assert
		assertThat(result).isEqualTo(ATTACHMENT_ID);
		final var inOrder = inOrder(accessControlServiceMock, artefactAttachmentServiceMock, noteRepositoryMock, revisionServiceMock, eventServiceMock);
		inOrder.verify(accessControlServiceMock).getErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, true, ProtectedResource.NOTE, RW);
		inOrder.verify(artefactAttachmentServiceMock).uploadAndLink(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), same(file), same(entity.getAttachments()));
		inOrder.verify(noteRepositoryMock).saveAndFlush(same(entity));
		inOrder.verify(revisionServiceMock).createNoteRevision(same(entity));
		inOrder.verify(eventServiceMock).createErrandNoteEvent(UPDATE, "Ärendenotering har uppdaterats.", ERRAND_ID, errandEntity, NOTE_ID, SECOND_REVISION, FIRST_REVISION);
		assertThat(entity.getAttachments()).extracting(AttachmentEntity::getId).containsExactly(ATTACHMENT_ID);
		assertThat(entity.getModifiedBy()).isEqualTo(USER);
		assertThat(entity.getModified()).isCloseTo(now(), within(1, SECONDS));
	}

	@Test
	void createNoteAttachmentToANoteThatIsNotFound() {

		// Arrange
		callerIs(USER);
		mockErrand();
		when(noteRepositoryMock.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID)).thenReturn(Optional.empty());

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class,
			() -> service.createNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, new MockMultipartFile("attachment", "content".getBytes())));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
		verify(noteRepositoryMock, never()).saveAndFlush(any());
		verifyNoInteractions(artefactAttachmentServiceMock, revisionServiceMock, eventServiceMock);
	}

	@Test
	void createNoteAttachmentWithoutCaller() {

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class,
			() -> service.createNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, new MockMultipartFile("attachment", "content".getBytes())));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		verifyNoInteractions(accessControlServiceMock, noteRepositoryMock, artefactAttachmentServiceMock, revisionServiceMock, eventServiceMock);
	}

	/**
	 * A note that already links attachments has the new one added to the same list.
	 */
	@Test
	void linkNoteAttachment() {

		// Arrange
		callerIs(USER);
		final var errandEntity = mockErrand();
		final var entity = mockNote();
		final var attachments = new ArrayList<>(List.of(AttachmentEntity.create().withId("linked")));
		entity.setAttachments(attachments);
		final var attachment = ErrandAttachment.create().withId(ATTACHMENT_ID);
		when(artefactAttachmentServiceMock.link(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, ATTACHMENT_ID, attachments)).thenReturn(attachment);
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(revisionServiceMock.createNoteRevision(any())).thenReturn(new RevisionResult(FIRST_REVISION, SECOND_REVISION));

		// Act
		final var result = service.linkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID);

		// Assert
		assertThat(result).isSameAs(attachment);
		final var inOrder = inOrder(accessControlServiceMock, artefactAttachmentServiceMock, noteRepositoryMock, revisionServiceMock, eventServiceMock);
		inOrder.verify(accessControlServiceMock).getErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, true, ProtectedResource.NOTE, RW);
		inOrder.verify(artefactAttachmentServiceMock).link(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), eq(ATTACHMENT_ID), same(attachments));
		inOrder.verify(noteRepositoryMock).saveAndFlush(same(entity));
		inOrder.verify(revisionServiceMock).createNoteRevision(same(entity));
		inOrder.verify(eventServiceMock).createErrandNoteEvent(UPDATE, "Ärendenotering har uppdaterats.", ERRAND_ID, errandEntity, NOTE_ID, SECOND_REVISION, FIRST_REVISION);
		assertThat(entity.getAttachments()).isSameAs(attachments);
		assertThat(entity.getModifiedBy()).isEqualTo(USER);
		assertThat(entity.getModified()).isCloseTo(now(), within(1, SECONDS));
	}

	/**
	 * A link that is refused, here as already made, leaves the note as it was, and writes neither a revision nor an event.
	 */
	@Test
	void linkNoteAttachmentThatIsRefused() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		when(artefactAttachmentServiceMock.link(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), eq(ATTACHMENT_ID), any()))
			.thenThrow(Problem.valueOf(CONFLICT, "already linked"));

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.linkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(CONFLICT);
		assertThat(entity.getModifiedBy()).isNull();
		assertThat(entity.getModified()).isNull();
		verify(noteRepositoryMock, never()).saveAndFlush(any());
		verifyNoInteractions(revisionServiceMock, eventServiceMock);
	}

	@Test
	void linkNoteAttachmentToANoteThatIsNotFound() {

		// Arrange
		callerIs(USER);
		mockErrand();
		when(noteRepositoryMock.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID)).thenReturn(Optional.empty());

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.linkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
		verify(noteRepositoryMock, never()).saveAndFlush(any());
		verifyNoInteractions(artefactAttachmentServiceMock, revisionServiceMock, eventServiceMock);
	}

	@Test
	void linkNoteAttachmentWithoutCaller() {

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.linkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		verifyNoInteractions(accessControlServiceMock, noteRepositoryMock, artefactAttachmentServiceMock, revisionServiceMock, eventServiceMock);
	}

	@Test
	void unlinkNoteAttachment() {

		// Arrange
		callerIs(USER);
		final var errandEntity = mockErrand();
		final var entity = mockNote();
		final var attachments = new ArrayList<>(List.of(AttachmentEntity.create().withId(ATTACHMENT_ID)));
		entity.setAttachments(attachments);
		when(noteRepositoryMock.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(revisionServiceMock.createNoteRevision(any())).thenReturn(new RevisionResult(FIRST_REVISION, SECOND_REVISION));

		// Act
		service.unlinkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID);

		// Assert
		final var inOrder = inOrder(accessControlServiceMock, artefactAttachmentServiceMock, noteRepositoryMock, revisionServiceMock, eventServiceMock);
		inOrder.verify(accessControlServiceMock).getErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, true, ProtectedResource.NOTE, RW);
		inOrder.verify(artefactAttachmentServiceMock).unlink(eq(ATTACHMENT_ID), same(attachments));
		inOrder.verify(noteRepositoryMock).saveAndFlush(same(entity));
		inOrder.verify(revisionServiceMock).createNoteRevision(same(entity));
		inOrder.verify(eventServiceMock).createErrandNoteEvent(UPDATE, "Ärendenotering har uppdaterats.", ERRAND_ID, errandEntity, NOTE_ID, SECOND_REVISION, FIRST_REVISION);
		assertThat(entity.getModifiedBy()).isEqualTo(USER);
		assertThat(entity.getModified()).isCloseTo(now(), within(1, SECONDS));
	}

	/**
	 * An attachment the note does not link leaves the note as it was, and writes neither a revision nor an event.
	 */
	@Test
	void unlinkNoteAttachmentThatIsNotLinked() {

		// Arrange
		callerIs(USER);
		mockErrand();
		final var entity = mockNote();
		doThrow(Problem.valueOf(NOT_FOUND, "not linked")).when(artefactAttachmentServiceMock).unlink(eq(ATTACHMENT_ID), any());

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.unlinkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(entity.getModifiedBy()).isNull();
		assertThat(entity.getModified()).isNull();
		verify(noteRepositoryMock, never()).saveAndFlush(any());
		verifyNoInteractions(revisionServiceMock, eventServiceMock);
	}

	@Test
	void unlinkNoteAttachmentWithoutCaller() {

		// Act
		final var problem = catchThrowableOfType(ThrowableProblem.class, () -> service.unlinkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID));

		// Assert
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		verifyNoInteractions(accessControlServiceMock, noteRepositoryMock, artefactAttachmentServiceMock, revisionServiceMock, eventServiceMock);
	}
}
