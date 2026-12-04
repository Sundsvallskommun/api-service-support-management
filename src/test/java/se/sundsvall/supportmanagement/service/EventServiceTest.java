package se.sundsvall.supportmanagement.service;

import generated.se.sundsvall.eventlog.Event;
import generated.se.sundsvall.eventlog.EventType;
import generated.se.sundsvall.eventlog.Metadata;
import generated.se.sundsvall.eventlog.PageEvent;
import generated.se.sundsvall.notes.Note;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.supportmanagement.api.model.errand.Errand;
import se.sundsvall.supportmanagement.api.model.notification.Notification;
import se.sundsvall.supportmanagement.api.model.revision.Revision;
import se.sundsvall.supportmanagement.integration.db.MetadataLabelRepository;
import se.sundsvall.supportmanagement.integration.db.NotificationDispatchRepository;
import se.sundsvall.supportmanagement.integration.db.StatusRepository;
import se.sundsvall.supportmanagement.integration.db.model.DbExternalTag;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;
import se.sundsvall.supportmanagement.integration.db.model.NotificationDispatchEntity;
import se.sundsvall.supportmanagement.integration.db.model.StakeholderEntity;
import se.sundsvall.supportmanagement.integration.db.model.StatusEntity;
import se.sundsvall.supportmanagement.integration.eventlog.EventlogClient;
import se.sundsvall.supportmanagement.model.enums.ErrandLifecycle;
import se.sundsvall.supportmanagement.model.enums.EventSubType;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.service.model.ErrandEventOptions;
import se.sundsvall.supportmanagement.service.model.ProcessCommand;
import se.sundsvall.supportmanagement.service.model.RevisionResult;

import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.LR;
import static generated.se.sundsvall.eventlog.ExecutingUser.TypeEnum.AD_USER;
import static java.time.OffsetDateTime.now;
import static java.time.temporal.ChronoUnit.SECONDS;
import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static se.sundsvall.dept44.support.Identifier.Type.AD_ACCOUNT;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.DECISION;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.ERRAND;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.LABEL;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.MESSAGE_CONVERSATION_EXTERNAL;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.MESSAGE_CONVERSATION_INTERNAL;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.MESSAGE_EMAIL_EXTERNAL;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.PROCESS;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.SIGNAL;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.STATUS;
import static se.sundsvall.supportmanagement.model.enums.EventSubType.SYSTEM;
import static se.sundsvall.supportmanagement.service.util.ServiceUtil.clearNotify;
import static se.sundsvall.supportmanagement.service.util.ServiceUtil.setNotify;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

	@Mock
	private NotificationService notificationServiceMock;

	@Mock
	private EventlogClient eventLogClientMock;

	@Mock
	private ApplicationEventPublisher eventPublisherMock;

	@Mock
	private NotificationDispatchRepository notificationDispatchRepositoryMock;

	@Mock
	private AccessControlService accessControlServiceMock;

	@Mock
	private ProcessEventPublisher processEventPublisherMock;

	@Mock
	private MetadataLabelRepository metadataLabelRepositoryMock;

	@Mock
	private StatusRepository statusRepositoryMock;

	@Mock
	private PageEvent pageEventMock;

	@Mock
	private Event eventMock;

	@InjectMocks
	private EventService service;

	@Captor
	private ArgumentCaptor<Event> eventCaptor;

	@Captor
	private ArgumentCaptor<Notification> notificationCaptor;

	@BeforeEach
	void beforeEach() {
		Identifier.set(Identifier.create().withType(AD_ACCOUNT).withValue("executingUserId"));
		lenient().when(eventLogClientMock.createEvent(any(), any(), any())).thenReturn(ResponseEntity.ok().build());
	}

	@AfterEach
	void clearIdentifier() {
		Identifier.remove();
		clearNotify();
	}

	@Test
	void createErrandEventWithAllDataPresent() {
		// Setup
		final var municipalityId = "2281";
		final var eventType = EventType.UPDATE;
		final var message = "message";
		final var errandId = randomUUID().toString();
		final var currentRevisionId = randomUUID().toString();
		final var currentRevisionVersion = 14;
		final var previousRevisionId = randomUUID().toString();
		final var previousRevisionVersion = 13;
		final var owner = "SupportManagement";
		final var sourceType = Errand.class.getSimpleName();
		final var assignedUserId = "assignedUserId";

		final var channel = "ESERVICE_INTERNAL";
		final var status = "OPEN";

		final var entity = ErrandEntity.create().withMunicipalityId(municipalityId).withId(errandId).withAssignedUserId(assignedUserId).withChannel(channel).withStatus(status).withStakeholders(List.of(StakeholderEntity.create()));
		final var currentRevision = Revision.create().withId(currentRevisionId).withVersion(currentRevisionVersion);
		final var previousRevision = Revision.create().withId(previousRevisionId).withVersion(previousRevisionVersion);
		final var executingUserId = "executingUserId";

		// Call
		service.createErrandEvent(eventType, message, entity, currentRevision, previousRevision, ERRAND);

		// Verifications and assertions
		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(errandId), eventCaptor.capture());

		final var event = eventCaptor.getValue();
		assertThat(event.getCreated()).isCloseTo(now(), within(2, SECONDS));
		assertThat(event.getExpires()).isNull();
		assertThat(event.getHistoryReference()).isEqualTo(currentRevisionId);
		assertThat(event.getMessage()).isEqualTo(message);
		assertThat(event.getExecutingUser()).isNotNull()
			.satisfies(eu -> {
				assertThat(eu.getType()).isEqualTo(AD_USER);
				assertThat(eu.getValue()).isEqualTo(executingUserId);
			});
		assertThat(event.getMetadata()).isNotNull()
			.extracting(
				Metadata::getKey,
				Metadata::getValue)
			.containsExactlyInAnyOrder(
				tuple("CurrentVersion", String.valueOf(currentRevisionVersion)),
				tuple("CurrentRevision", currentRevisionId),
				tuple("PreviousVersion", String.valueOf(previousRevisionVersion)),
				tuple("PreviousRevision", previousRevisionId),
				tuple("Channel", channel),
				tuple("Status", status),
				tuple("ExecutedBy", executingUserId));
		assertThat(event.getOwner()).isEqualTo(owner);
		assertThat(event.getSourceType()).isEqualTo(sourceType);
		assertThat(event.getType()).isEqualTo(eventType);

		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(entity));
		verify(notificationServiceMock).createNotification(same(entity), notificationCaptor.capture());
		final var notification = notificationCaptor.getValue();
		assertThat(notification.getCreatedBy()).isEqualTo(executingUserId);

		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getValue().getErrandId()).isEqualTo(errandId);
	}

	@Test
	void createErrandEventWithNoCurrentRevisionOrExecutingUser() {
		// Setup
		final var municipalityId = "2281";
		final var eventType = EventType.CREATE;
		final var message = "message";
		final var errandId = randomUUID().toString();
		final var owner = "SupportManagement";
		final var sourceType = Errand.class.getSimpleName();

		final var entity = ErrandEntity.create().withMunicipalityId(municipalityId).withId(errandId);

		// Call
		service.createErrandEvent(eventType, message, entity, null, null, ERRAND);

		// Verifications and assertions
		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(errandId), eventCaptor.capture());

		final var event = eventCaptor.getValue();
		assertThat(event.getCreated()).isCloseTo(now(), within(2, SECONDS));
		assertThat(event.getExpires()).isNull();
		assertThat(event.getHistoryReference()).isNull();
		assertThat(event.getMessage()).isEqualTo(message);
		assertThat(event.getExecutingUser()).isNotNull()
			.satisfies(eu -> {
				assertThat(eu.getType()).isEqualTo(AD_USER);
				assertThat(eu.getValue()).isEqualTo("executingUserId");
			});
		assertThat(event.getMetadata()).isNotNull()
			.extracting(Metadata::getKey, Metadata::getValue)
			.containsExactly(tuple("ExecutedBy", "executingUserId"));
		assertThat(event.getOwner()).isEqualTo(owner);
		assertThat(event.getSourceType()).isEqualTo(sourceType);
		assertThat(event.getType()).isEqualTo(eventType);
		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(entity, true));
	}

	@Test
	void createErrandEventWithNoPreviousRevisionOrExecutingUser() {
		// Setup
		final var municipalityId = "2281";
		final var eventType = EventType.CREATE;
		final var message = "message";
		final var errandId = randomUUID().toString();
		final var currentRevisionId = randomUUID().toString();
		final var currentRevisionVersion = 0;
		final var owner = "SupportManagement";
		final var sourceType = Errand.class.getSimpleName();
		final var assignedUserId = "assignedUserId";

		final var entity = ErrandEntity.create().withMunicipalityId(municipalityId).withId(errandId).withAssignedUserId(assignedUserId);
		final var currentRevision = Revision.create().withId(currentRevisionId).withVersion(currentRevisionVersion);

		// Call
		service.createErrandEvent(eventType, message, entity, currentRevision, null, ERRAND);

		// Verifications and assertions
		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(errandId), eventCaptor.capture());

		final var event = eventCaptor.getValue();
		assertThat(event.getCreated()).isCloseTo(now(), within(2, SECONDS));
		assertThat(event.getExpires()).isNull();
		assertThat(event.getHistoryReference()).isEqualTo(currentRevisionId);
		assertThat(event.getMessage()).isEqualTo(message);
		assertThat(event.getMetadata()).isNotNull()
			.extracting(
				Metadata::getKey,
				Metadata::getValue)
			.containsExactlyInAnyOrder(
				tuple("CurrentVersion", String.valueOf(currentRevisionVersion)),
				tuple("CurrentRevision", currentRevisionId),
				tuple("ExecutedBy", "executingUserId"));
		assertThat(event.getExecutingUser()).isNotNull()
			.satisfies(eu -> {
				assertThat(eu.getType()).isEqualTo(AD_USER);
				assertThat(eu.getValue()).isEqualTo("executingUserId");
			});
		assertThat(event.getOwner()).isEqualTo(owner);
		assertThat(event.getSourceType()).isEqualTo(sourceType);
		assertThat(event.getType()).isEqualTo(eventType);
		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(entity, true));
	}

	@Test
	void createErrandNoteEventWithAllDataPresent() {
		// Setup
		final var municipalityId = "2281";
		final var eventType = EventType.UPDATE;
		final var message = "message";
		final var logKey = randomUUID().toString();
		final var caseId = randomUUID().toString();
		final var errandEntity = ErrandEntity.create().withMunicipalityId(municipalityId).withExternalTags(List.of(new DbExternalTag().withValue(caseId).withKey("CaseId")));
		final var noteId = randomUUID().toString();
		final var currentRevisionId = randomUUID().toString();
		final var currentRevisionVersion = 14;
		final var previousRevisionId = randomUUID().toString();
		final var previousRevisionVersion = 13;
		final var owner = "SupportManagement";
		final var sourceType = Note.class.getSimpleName();

		final var currentRevision = Revision.create().withId(currentRevisionId).withVersion(currentRevisionVersion);
		final var previousRevision = Revision.create().withId(previousRevisionId).withVersion(previousRevisionVersion);
		final var executingUserId = "executingUserId";

		// Call
		service.createErrandNoteEvent(eventType, message, logKey, errandEntity, noteId, currentRevision, previousRevision);

		// Verifications and assertions
		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(logKey), eventCaptor.capture());

		final var event = eventCaptor.getValue();
		assertThat(event.getCreated()).isCloseTo(now(), within(2, SECONDS));
		assertThat(event.getExpires()).isNull();
		assertThat(event.getHistoryReference()).isEqualTo(currentRevisionId);
		assertThat(event.getMessage()).isEqualTo(message);
		assertThat(event.getMetadata()).isNotNull()
			.extracting(
				Metadata::getKey,
				Metadata::getValue)
			.containsExactlyInAnyOrder(
				tuple("CaseId", caseId),
				tuple("NoteId", noteId),
				tuple("CurrentVersion", String.valueOf(currentRevisionVersion)),
				tuple("CurrentRevision", currentRevisionId),
				tuple("PreviousVersion", String.valueOf(previousRevisionVersion)),
				tuple("PreviousRevision", previousRevisionId),
				tuple("ExecutedBy", executingUserId));
		assertThat(event.getExecutingUser()).isNotNull()
			.satisfies(eu -> {
				assertThat(eu.getType()).isEqualTo(AD_USER);
				assertThat(eu.getValue()).isEqualTo(executingUserId);
			});
		assertThat(event.getOwner()).isEqualTo(owner);
		assertThat(event.getSourceType()).isEqualTo(sourceType);
		assertThat(event.getType()).isEqualTo(eventType);
		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(errandEntity));
	}

	@Test
	void createErrandNoteEventWithNoPreviousRevisionOrExecutingUser() {
		// Setup
		final var municipalityId = "2281";
		final var eventType = EventType.CREATE;
		final var message = "message";
		final var logKey = randomUUID().toString();
		final var caseId = randomUUID().toString();
		final var errandEntity = ErrandEntity.create().withMunicipalityId(municipalityId).withExternalTags(List.of(new DbExternalTag().withValue(caseId).withKey("CaseId")));
		final var noteId = randomUUID().toString();
		final var currentRevisionId = randomUUID().toString();
		final var currentRevisionVersion = 0;
		final var owner = "SupportManagement";
		final var sourceType = Note.class.getSimpleName();

		final var currentRevision = Revision.create().withId(currentRevisionId).withVersion(currentRevisionVersion);

		// Call
		service.createErrandNoteEvent(eventType, message, logKey, errandEntity, noteId, currentRevision, null);

		// Verifications and assertions
		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(logKey), eventCaptor.capture());

		final var event = eventCaptor.getValue();
		assertThat(event.getCreated()).isCloseTo(now(), within(2, SECONDS));
		assertThat(event.getExpires()).isNull();
		assertThat(event.getHistoryReference()).isEqualTo(currentRevisionId);
		assertThat(event.getMessage()).isEqualTo(message);
		assertThat(event.getMetadata()).isNotNull()
			.extracting(
				Metadata::getKey,
				Metadata::getValue)
			.containsExactlyInAnyOrder(
				tuple("CaseId", caseId),
				tuple("NoteId", noteId),
				tuple("CurrentVersion", String.valueOf(currentRevisionVersion)),
				tuple("CurrentRevision", currentRevisionId),
				tuple("ExecutedBy", "executingUserId"));
		assertThat(event.getExecutingUser()).isNotNull()
			.satisfies(eu -> {
				assertThat(eu.getType()).isEqualTo(AD_USER);
				assertThat(eu.getValue()).isEqualTo("executingUserId");
			});
		assertThat(event.getOwner()).isEqualTo(owner);
		assertThat(event.getSourceType()).isEqualTo(sourceType);
		assertThat(event.getType()).isEqualTo(eventType);
		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(errandEntity));
	}

	@Captor
	private ArgumentCaptor<NotificationDispatchEntity> dispatchCaptor;

	@Test
	void createErrandEventWithoutSendNotificationStillReachesSubscribers() {
		// Setup — sendNotification=false, as when an errand is created
		final var municipalityId = "2281";
		final var namespace = "MY_NAMESPACE";
		final var eventType = EventType.CREATE;
		final var message = "Ärende skapat";
		final var errandId = randomUUID().toString();

		final var entity = ErrandEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withId(errandId)
			.withAssignedUserId("assignedUserId");

		// Call
		service.createErrandEvent(eventType, message, entity, null, null, false, ERRAND);

		// Verify the subscribers are left to their subscriptions, while the assigned user is not notified
		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		final var dispatch = dispatchCaptor.getValue();
		assertThat(dispatch.getErrandId()).isEqualTo(errandId);
		assertThat(dispatch.getMunicipalityId()).isEqualTo(municipalityId);
		assertThat(dispatch.getNamespace()).isEqualTo(namespace);
		assertThat(dispatch.getEventType()).isEqualTo("CREATE");
		assertThat(dispatch.getDescription()).isEqualTo(message);
		assertThat(dispatch.getSubType()).isEqualTo(ERRAND.getValue());
		assertThat(dispatch.getAddedLabelIds()).isEmpty();
		verifyNoInteractions(notificationServiceMock);
	}

	@Test
	void createErrandEventCarriesTheAddedLabelsToSubscribers() {
		final var entity = ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("MY_NAMESPACE")
			.withId(randomUUID().toString());

		service.createErrandEvent(EventType.UPDATE, "Ärendet har uppdaterats.", entity, null, ERRAND, new ErrandEventOptions(false, null, Set.of("label-1", "label-2")));

		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getValue().getAddedLabelIds()).containsExactlyInAnyOrder("label-1", "label-2");
		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(entity));
		verifyNoInteractions(notificationServiceMock);
	}

	@Test
	void createLabelEventsLogsOneEventForEveryLabel() {
		final var entity = ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("MY_NAMESPACE")
			.withId(randomUUID().toString())
			.withAssignedUserId("anna01");
		final var actor = Identifier.create().withType(AD_ACCOUNT).withValue("bert02");
		final var labelIds = List.of("lex-label", "path-label", "gone-label");
		when(metadataLabelRepositoryMock.findAllById(labelIds)).thenReturn(List.of(
			MetadataLabelEntity.create().withId("lex-label").withDisplayName("LEX").withResourcePath("ACCESS/LEX"),
			MetadataLabelEntity.create().withId("path-label").withResourcePath("RISK/HIGH_HSL")));

		service.createLabelEvents(EventType.UPDATE, entity, new RevisionResult(null, null), labelIds, actor);

		// Each label is told of by its display name, or by what there is of it without one
		verify(eventLogClientMock, times(3)).createEvent(eq("2281"), eq(entity.getId()), eventCaptor.capture());
		assertThat(eventCaptor.getAllValues())
			.extracting(Event::getType, Event::getSubType, Event::getMessage)
			.containsExactly(
				tuple(EventType.UPDATE, LABEL.getValue(), "Ärendet uppdaterat med etikett \"LEX\""),
				tuple(EventType.UPDATE, LABEL.getValue(), "Ärendet uppdaterat med etikett \"RISK/HIGH_HSL\""),
				tuple(EventType.UPDATE, LABEL.getValue(), "Ärendet uppdaterat med etikett \"gone-label\""));
		assertThat(eventCaptor.getAllValues()).allSatisfy(event -> assertThat(event.getExecutingUser().getValue()).isEqualTo("bert02"));

		// and carries the one label it is about to the subscribers
		verify(notificationDispatchRepositoryMock, times(3)).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getAllValues())
			.extracting(NotificationDispatchEntity::getSubType, NotificationDispatchEntity::getAddedLabelIds, NotificationDispatchEntity::getExecutingUserId)
			.containsExactly(
				tuple(LABEL.getValue(), Set.of("lex-label"), "bert02"),
				tuple(LABEL.getValue(), Set.of("path-label"), "bert02"),
				tuple(LABEL.getValue(), Set.of("gone-label"), "bert02"));

		// The change the labels were added in notifies the assigned user and subscribes them, so the labels do neither
		verifyNoInteractions(notificationServiceMock);
		verify(eventPublisherMock, never()).publishEvent(any());
	}

	@ParameterizedTest
	@CsvSource(nullValues = "null", value = {
		// The status is told of by its display name
		"Pågående, Status har ändrats till \"Pågående\"",
		// or by its name, for a status without a display name
		"null, Status har ändrats till \"ONGOING\"",
		"' ', Status har ändrats till \"ONGOING\""
	})
	void createStatusChangeEvent(final String displayName, final String expectedMessage) {
		final var entity = ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("MY_NAMESPACE")
			.withId(randomUUID().toString())
			.withStatus("ONGOING")
			.withAssignedUserId("anna01");
		when(statusRepositoryMock.findByNamespaceAndMunicipalityIdAndName("MY_NAMESPACE", "2281", "ONGOING"))
			.thenReturn(Optional.of(StatusEntity.create().withName("ONGOING").withDisplayName(displayName)));

		service.createStatusChangeEvent(entity, null, null);

		verify(eventLogClientMock).createEvent(eq("2281"), eq(entity.getId()), eventCaptor.capture());
		assertThat(eventCaptor.getValue().getType()).isEqualTo(EventType.UPDATE);
		assertThat(eventCaptor.getValue().getSubType()).isEqualTo(STATUS.getValue());
		assertThat(eventCaptor.getValue().getMessage()).isEqualTo(expectedMessage);
		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getValue().getDescription()).isEqualTo(expectedMessage);
		// The change the status changed in notifies the assigned user, so the status change does not
		verifyNoInteractions(notificationServiceMock);
	}

	@Test
	void createStatusChangeEventForAStatusNoLongerDefined() {
		final var entity = ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("MY_NAMESPACE")
			.withId(randomUUID().toString())
			.withStatus("REMOVED");
		when(statusRepositoryMock.findByNamespaceAndMunicipalityIdAndName("MY_NAMESPACE", "2281", "REMOVED")).thenReturn(Optional.empty());

		service.createStatusChangeEvent(entity, null, null);

		verify(eventLogClientMock).createEvent(eq("2281"), eq(entity.getId()), eventCaptor.capture());
		assertThat(eventCaptor.getValue().getMessage()).isEqualTo("Status har ändrats till \"REMOVED\"");
	}

	@Test
	void createStatusChangeEventOnBehalfOfAUserRecordsThemAsTheOneWhoActed() {
		final var entity = ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("MY_NAMESPACE")
			.withId(randomUUID().toString())
			.withStatus("ONGOING");
		final var actor = Identifier.create().withType(AD_ACCOUNT).withValue("bert02");
		when(statusRepositoryMock.findByNamespaceAndMunicipalityIdAndName("MY_NAMESPACE", "2281", "ONGOING")).thenReturn(Optional.empty());

		service.createStatusChangeEvent(entity, null, null, actor);

		verify(eventLogClientMock).createEvent(eq("2281"), eq(entity.getId()), eventCaptor.capture());
		assertThat(eventCaptor.getValue().getSubType()).isEqualTo(STATUS.getValue());
		assertThat(eventCaptor.getValue().getMetadata()).extracting(Metadata::getKey, Metadata::getValue)
			.contains(tuple("ExecutedBy", "bert02"));
		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getValue().getExecutingUserId()).isEqualTo("bert02");
		verifyNoInteractions(notificationServiceMock);
	}

	@Test
	void createLabelEventsWithoutLabelsLogsNothing() {
		final var entity = ErrandEntity.create().withId(randomUUID().toString());

		service.createLabelEvents(EventType.CREATE, entity, null, Set.of(), null);
		service.createLabelEvents(EventType.CREATE, entity, null, null, null);

		verifyNoInteractions(metadataLabelRepositoryMock, eventLogClientMock, notificationDispatchRepositoryMock, notificationServiceMock, eventPublisherMock);
	}

	@Test
	void createErrandEventReachesTheSubscribersAlthoughTheAssignedUserCannotBeNotified() {
		// The one who acted may be refused something on the errand, which must not keep the subscribers from hearing of it
		final var entity = ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("MY_NAMESPACE")
			.withId(randomUUID().toString())
			.withAssignedUserId("anna01");
		when(notificationServiceMock.createNotification(same(entity), any())).thenThrow(new RuntimeException("Forbidden"));

		service.createErrandEvent(EventType.UPDATE, "Meddelande skickat", entity, null, null, true, MESSAGE_CONVERSATION_INTERNAL);

		verify(notificationServiceMock).createNotification(same(entity), any());
		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getValue().getSubType()).isEqualTo(MESSAGE_CONVERSATION_INTERNAL.getValue());
	}

	@ParameterizedTest
	@EnumSource(value = EventSubType.class, names = {
		"ASSIGNMENT", "ERRAND_ACTIVATION", "LABEL", "PHASE", "STATUS"
	})
	void createEventLoggedAlongsideErrandChangeLeavesSubscribingToTheChangeItIsPartOf(final EventSubType subtype) {
		// The errand event logged alongside already subscribes the assignee, so this event does not, while the process is
		// told of it as of any other event
		final var entity = ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("MY_NAMESPACE")
			.withId(randomUUID().toString())
			.withAssignedUserId("anna01");

		service.createErrandEvent(EventType.UPDATE, "Ärendet har ändrats.", entity, null, null, false, subtype);

		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getValue().getSubType()).isEqualTo(subtype.getValue());
		verify(processEventPublisherMock).publish(entity, EventType.UPDATE, subtype, "executingUserId", null, null, false);
		verifyNoInteractions(eventPublisherMock, notificationServiceMock);
	}

	@Test
	void createErrandEventOnBehalfOfAUserRecordsThemAsTheOneWhoActed() {
		// Setup — a scheduled job carrying out what a user did elsewhere, so the caller is not the one who acted
		final var errandId = randomUUID().toString();
		final var entity = ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("MY_NAMESPACE")
			.withId(errandId);
		final var actor = Identifier.create().withType(AD_ACCOUNT).withValue("handler");

		// Call
		service.createErrandEvent(EventType.UPDATE, "Ny händelse för topic", entity, null, null, false, MESSAGE_CONVERSATION_EXTERNAL, actor);

		// Verify the event log and the dispatch both name the actor, which is what keeps them from being notified of it
		verify(eventLogClientMock).createEvent(eq("2281"), eq(errandId), eventCaptor.capture());
		assertThat(eventCaptor.getValue().getMetadata()).extracting(Metadata::getKey, Metadata::getValue)
			.contains(tuple("ExecutedBy", "handler"));
		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getValue().getExecutingUserId()).isEqualTo("handler");
	}

	@Test
	void createErrandEventWhenRequestAsksNotToNotifyNotifiesNoOne() {
		// Setup — the request carried X-notify: false
		final var municipalityId = "2281";
		final var namespace = "MY_NAMESPACE";
		final var errandId = randomUUID().toString();
		final var entity = ErrandEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withId(errandId)
			.withAssignedUserId("assignedUserId");
		setNotify("false");

		// Call
		service.createErrandEvent(EventType.UPDATE, "Ärende uppdaterat", entity, null, null, ERRAND);

		// Verify the update is logged and auto subscribed to, but neither notifies the assigned user nor reaches any subscriber
		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(errandId), any());
		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(entity));
		verifyNoInteractions(notificationServiceMock, notificationDispatchRepositoryMock);
	}

	@Test
	void createErrandEventCreateWhenRequestAsksNotToNotifyNotifiesNoOne() {
		// Setup — the request carried X-notify: false, so not even the namespace subscribers hear of the new errand
		final var municipalityId = "2281";
		final var errandId = randomUUID().toString();
		final var entity = ErrandEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace("MY_NAMESPACE")
			.withId(errandId);
		setNotify("false");

		// Call
		service.createErrandEvent(EventType.CREATE, "Ärende skapat", entity, null, null, false, ERRAND);

		// Verify
		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(errandId), any());
		verifyNoInteractions(notificationServiceMock, notificationDispatchRepositoryMock);
	}

	@Test
	void createErrandNoteEventWhenRequestAsksNotToNotifyNotifiesNoSubscriber() {
		// Setup — the request carried X-notify: false
		final var municipalityId = "2281";
		final var namespace = "MY_NAMESPACE";
		final var errandId = randomUUID().toString();
		final var logKey = randomUUID().toString();
		final var errandEntity = ErrandEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withId(errandId)
			.withAssignedUserId("assignedUserId");
		setNotify("false");

		// Call
		service.createErrandNoteEvent(EventType.CREATE, "Anteckning skapad", logKey, errandEntity, randomUUID().toString(), null, null);

		// Verify the note is logged, auto subscribed to and notifies the assigned user as before, but reaches no subscriber
		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(logKey), any());
		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(errandEntity));
		verify(notificationServiceMock).createNotification(same(errandEntity), any());
		verifyNoInteractions(notificationDispatchRepositoryMock);
	}

	@Test
	void readEvents() {
		final var namespace = "namespace";
		final var municipalityId = "2281";
		final var errandId = randomUUID().toString();
		final var pageable = Pageable.unpaged();

		when(eventLogClientMock.getEvents(municipalityId, errandId, pageable)).thenReturn(pageEventMock);
		when(pageEventMock.getContent()).thenReturn(List.of(eventMock, eventMock, eventMock));
		when(pageEventMock.getTotalElements()).thenReturn(3L);
		when(eventMock.getType()).thenReturn(EventType.CREATE, EventType.UPDATE, EventType.DELETE);

		final var pagedEvents = service.readEvents(namespace, municipalityId, errandId, pageable);

		verify(accessControlServiceMock).verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.EVENT, LR);
		verify(eventMock, times(3)).getType();
		verify(pageEventMock).getTotalElements();

		assertThat(pagedEvents.getContent()).hasSize(3)
			.extracting(
				se.sundsvall.supportmanagement.api.model.event.Event::getType)
			.containsExactly(
				se.sundsvall.supportmanagement.api.model.event.EventType.CREATE,
				se.sundsvall.supportmanagement.api.model.event.EventType.UPDATE,
				se.sundsvall.supportmanagement.api.model.event.EventType.DELETE);
	}

	@Test
	void readUnknownEvents() {

		final var namespace = "namespace";
		final var errandId = randomUUID().toString();
		final var pageable = Pageable.unpaged();
		final var municipalityId = "2281";

		when(eventLogClientMock.getEvents(municipalityId, errandId, pageable)).thenReturn(pageEventMock);
		when(pageEventMock.getContent()).thenReturn(List.of(eventMock, eventMock, eventMock, eventMock, eventMock, eventMock));
		when(pageEventMock.getTotalElements()).thenReturn(6L);
		when(eventMock.getType()).thenReturn(EventType.ACCESS, EventType.CANCEL, EventType.DROP, EventType.EXECUTE, EventType.READ, null);

		final var pagedEvents = service.readEvents(namespace, municipalityId, errandId, pageable);

		verify(accessControlServiceMock).verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.EVENT, LR);
		verify(eventMock, times(6)).getType();
		verify(pageEventMock).getTotalElements();

		assertThat(pagedEvents.getContent()).hasSize(6)
			.extracting(se.sundsvall.supportmanagement.api.model.event.Event::getType)
			.containsOnly(se.sundsvall.supportmanagement.api.model.event.EventType.UNKNOWN);
	}

	/**
	 * A write made by a process engine gives a notification whose sender is the value of the identifier, although it is
	 * not an ad account.
	 */
	@Test
	void aNotificationOfAWriteMadeByAProcessNamesTheProcessAsItsSender() {
		Identifier.set(Identifier.parse("pw-alkt; type=processEngine"));

		final var entity = ErrandEntity.create().withMunicipalityId("2281").withId(randomUUID().toString()).withAssignedUserId("assignedUserId");

		service.createErrandEvent(EventType.UPDATE, "message", entity, null, null, ERRAND);

		verify(notificationServiceMock).createNotification(same(entity), notificationCaptor.capture());
		assertThat(notificationCaptor.getValue().getCreatedBy()).isEqualTo("pw-alkt");
	}

	@Test
	void anErrandNotificationKeepsItsOwnTextWhenGivenOne() {
		// The event is told with its new text, while the assigned user is notified with the text they always were
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withId(randomUUID().toString()).withAssignedUserId("assignedUserId");

		service.createErrandEvent(EventType.UPDATE, "Meddelande mottaget via e-post", entity, null, MESSAGE_EMAIL_EXTERNAL, new ErrandEventOptions(true, null, Set.of(), "Nytt meddelande"));

		verify(eventLogClientMock).createEvent(eq("2281"), eq(entity.getId()), eventCaptor.capture());
		assertThat(eventCaptor.getValue().getMessage()).isEqualTo("Meddelande mottaget via e-post");
		verify(notificationServiceMock).createNotification(same(entity), notificationCaptor.capture());
		assertThat(notificationCaptor.getValue().getDescription()).isEqualTo("Nytt meddelande");
		verify(notificationDispatchRepositoryMock).save(dispatchCaptor.capture());
		assertThat(dispatchCaptor.getValue().getDescription()).isEqualTo("Meddelande mottaget via e-post");
	}

	@Test
	void aNotificationOfAWriteMadeWithoutAnIdentityHasNoSender() {
		Identifier.remove();

		final var entity = ErrandEntity.create().withMunicipalityId("2281").withId(randomUUID().toString()).withAssignedUserId("assignedUserId");

		service.createErrandEvent(EventType.UPDATE, "message", entity, null, null, ERRAND);

		verify(notificationServiceMock).createNotification(same(entity), notificationCaptor.capture());
		assertThat(notificationCaptor.getValue().getCreatedBy()).isNull();
	}

	@Test
	void everyErrandEventIsHandedToTheProcessPublisher() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString());

		service.createErrandEvent(EventType.UPDATE, "message", entity, null, null, ERRAND);

		verify(processEventPublisherMock).publish(entity, EventType.UPDATE, ERRAND, "executingUserId", null, null, false);
	}

	@Test
	@DisplayName("Verification that an event which sends no notification still reaches the process, since an outbox row is no notice to a handler")
	void anEventThatNotifiesNobodyIsStillPublished() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString());

		service.createErrandEvent(EventType.DELETE, "message", entity, null, null, false, ERRAND);

		verify(notificationServiceMock, never()).createNotification(any(), any());
		verify(processEventPublisherMock).publish(entity, EventType.DELETE, ERRAND, "executingUserId", null, null, false);
	}

	@Test
	@DisplayName("Verification that the removal of an errand is told to its process without an event being written or anyone notified")
	void aDeletionIsPublishedWithoutAnEvent() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString()).withAssignedUserId("assignedUserId");

		service.publishDeletionToProcess(entity);

		verify(processEventPublisherMock).publish(entity, EventType.DELETE, ERRAND, "executingUserId", null, null, false);
		verifyNoInteractions(eventLogClientMock, notificationServiceMock, notificationDispatchRepositoryMock, eventPublisherMock);
	}

	@Test
	@DisplayName("Verification that a command carries the key a handler chose through to publication, where it is never resolved again")
	void aCommandIsCarriedThroughToThePublisher() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString());
		final var command = new ProcessCommand("alkt-tillsyn", null);

		service.createProcessCommandEvent(EventType.CREATE, "message", entity, PROCESS, command);

		verify(processEventPublisherMock).publish(entity, EventType.CREATE, PROCESS, "executingUserId", null, command, false);
	}

	@Test
	@DisplayName("Verification that a command is logged on the errand like any other event, but points at no revision since a command changes nothing on the errand")
	void aCommandIsLoggedWithoutARevision() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString());

		service.createProcessCommandEvent(EventType.UPDATE, "message", entity, SIGNAL, new ProcessCommand(null, "granskning-godkand"));

		verify(eventLogClientMock).createEvent(eq("2281"), eq(entity.getId()), eventCaptor.capture());
		assertThat(eventCaptor.getValue().getHistoryReference()).isNull();
		assertThat(eventCaptor.getValue().getMetadata()).extracting(Metadata::getKey).doesNotContain("CurrentRevision", "CurrentVersion", "PreviousRevision", "PreviousVersion");
	}

	@Test
	@DisplayName("Verification that an event without notification is logged and reaches the process, but notifies neither the handler of the errand nor its subscribers")
	void anErrandEventWithoutNotificationNotifiesNoOne() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString()).withAssignedUserId("assignedUserId");

		service.createErrandEventWithoutNotification(EventType.UPDATE, "message", entity, null, null, ERRAND);

		verify(eventLogClientMock).createEvent(eq("2281"), eq(entity.getId()), any());
		verify(processEventPublisherMock).publish(entity, EventType.UPDATE, ERRAND, "executingUserId", null, null, false);
		verifyNoInteractions(notificationServiceMock, notificationDispatchRepositoryMock);
	}

	@Test
	@DisplayName("Verification that a command notifies neither the handler of the errand nor its subscribers")
	void aCommandNotifiesNoOne() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString()).withAssignedUserId("assignedUserId");

		service.createProcessCommandEvent(EventType.UPDATE, "message", entity, SIGNAL, new ProcessCommand(null, "granskning-godkand"));
		service.createProcessCommandEvent(EventType.UPDATE, "message", entity, PROCESS, new ProcessCommand("alkt-tillsyn", null));

		verify(eventLogClientMock, times(2)).createEvent(eq("2281"), eq(entity.getId()), any());
		verifyNoInteractions(notificationServiceMock, notificationDispatchRepositoryMock);
	}

	@Test
	@DisplayName("Verification that a command without anything to hand on - one the process already has on its way - is logged like any other, and not handed on to the process")
	void aCommandOnItsWayIsLoggedWithoutBeingPublished() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString());

		service.createProcessCommandEvent(EventType.UPDATE, "message", entity, PROCESS, null);

		verify(eventLogClientMock).createEvent(eq("2281"), eq(entity.getId()), eventCaptor.capture());
		assertThat(eventCaptor.getValue().getType()).isEqualTo(EventType.UPDATE);
		assertThat(eventCaptor.getValue().getSubType()).isEqualTo("PROCESS");
		assertThat(eventCaptor.getValue().getMessage()).isEqualTo("message");
		assertThat(eventCaptor.getValue().getHistoryReference()).isNull();
		verifyNoInteractions(processEventPublisherMock);
	}

	/**
	 * A change to a decision is logged as an update of the errand without a revision, and whether it concludes the
	 * decision is carried through to the publisher untouched.
	 */
	@ParameterizedTest
	@ValueSource(booleans = {
		true, false
	})
	@DisplayName("Verification that a change to a decision is logged and published as an update with the sub type DECISION")
	void aDecisionEventIsLoggedAndPublished(final boolean concludesDecision) {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString()).withAssignedUserId("assignedUserId");

		service.createDecisionEvent("message", entity, concludesDecision);

		verify(eventLogClientMock).createEvent(eq("2281"), eq(entity.getId()), eventCaptor.capture());
		assertThat(eventCaptor.getValue().getType()).isEqualTo(EventType.UPDATE);
		assertThat(eventCaptor.getValue().getSubType()).isEqualTo("DECISION");
		assertThat(eventCaptor.getValue().getMessage()).isEqualTo("message");
		assertThat(eventCaptor.getValue().getHistoryReference()).isNull();
		verify(notificationServiceMock).createNotification(same(entity), any());
		verify(notificationDispatchRepositoryMock).save(any());
		verify(processEventPublisherMock).publish(entity, EventType.UPDATE, DECISION, "executingUserId", null, null, concludesDecision);
	}

	@Test
	@DisplayName("Verification that an event about a draft is logged but notifies neither its handler nor its subscribers")
	void anErrandEventOfADraftNotifiesNobody() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString()).withAssignedUserId("assignedUserId").withLifecycle(ErrandLifecycle.DRAFT);

		service.createErrandEvent(EventType.UPDATE, "message", entity, null, null, ERRAND);
		service.createDecisionEvent("message", entity, true);

		verify(eventLogClientMock, times(2)).createEvent(eq("2281"), eq(entity.getId()), any());
		verifyNoInteractions(notificationServiceMock, notificationDispatchRepositoryMock);
	}

	@Test
	@DisplayName("Verification that a note event about a draft is logged but notifies neither its handler nor its subscribers")
	void aNoteEventOfADraftNotifiesNobody() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString()).withAssignedUserId("assignedUserId").withLifecycle(ErrandLifecycle.DRAFT);

		service.createErrandNoteEvent(EventType.CREATE, "message", "logKey", entity, randomUUID().toString(), null, null);

		verify(eventLogClientMock).createEvent(eq("2281"), eq("logKey"), any());
		verifyNoInteractions(notificationServiceMock, notificationDispatchRepositoryMock);
	}

	@Test
	@DisplayName("Verification that an event about an active errand notifies its handler and its subscribers")
	void anErrandEventOfAnActiveErrandNotifies() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString()).withAssignedUserId("assignedUserId").withLifecycle(ErrandLifecycle.ACTIVE);

		service.createErrandEvent(EventType.UPDATE, "message", entity, null, null, ERRAND);

		verify(notificationServiceMock).createNotification(same(entity), any());
		verify(notificationDispatchRepositoryMock).save(any());
	}

	@Test
	@DisplayName("Verification that a note event about an active errand notifies its handler and its subscribers, and runs the auto-subscribe")
	void aNoteEventOfAnActiveErrandNotifies() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString()).withAssignedUserId("assignedUserId").withLifecycle(ErrandLifecycle.ACTIVE);

		service.createErrandNoteEvent(EventType.UPDATE, "message", "logKey", entity, randomUUID().toString(), null, null);

		verify(notificationServiceMock).createNotification(same(entity), any());
		verify(notificationDispatchRepositoryMock).save(any());
		verify(eventPublisherMock).publishEvent(new AutoSubscribeEvent(entity));
	}

	@Test
	@DisplayName("Verification that a note event is no errand event, and reaches no process")
	void aNoteEventIsNotPublished() {
		final var entity = ErrandEntity.create().withMunicipalityId("2281").withNamespace("ALKT").withId(randomUUID().toString());

		service.createErrandNoteEvent(EventType.CREATE, "message", "logKey", entity, randomUUID().toString(), null, null);

		verifyNoInteractions(processEventPublisherMock);
	}

	@Test
	@DisplayName("Verification that the audit event's executing user comes from the startedBy parameter, not the thread-local Identifier - createLabelMoveEvent runs on a worker thread where that thread-local was never set. An unparseable startedBy (no caller was ever recorded) falls back to a CUSTOM identifier carrying just that value.")
	void createLabelMoveEventLogsAggregatedSystemEvent() {
		final var municipalityId = "2281";
		final var labelId = randomUUID().toString();
		final var startedBy = "joe01doe";
		final var message = "Label moved under new-parent, 3 errand(s) restowed";
		Identifier.remove();

		service.createLabelMoveEvent(municipalityId, labelId, startedBy, message);

		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(labelId), eventCaptor.capture());

		final var event = eventCaptor.getValue();
		assertThat(event.getType()).isEqualTo(EventType.UPDATE);
		assertThat(event.getMessage()).isEqualTo(message);
		assertThat(event.getSourceType()).isEqualTo(MetadataLabelEntity.class.getSimpleName());
		assertThat(event.getSubType()).isEqualTo(SYSTEM.getValue());
		assertThat(event.getHistoryReference()).isNull();
		assertThat(event.getExecutingUser()).isNotNull()
			.satisfies(eu -> assertThat(eu.getValue()).isEqualTo(startedBy));
	}

	@Test
	@DisplayName("Verification that a startedBy carrying an encoded identifier (MetadataService#startedBy(), via Identifier#toHeaderValue()) is rebuilt with its original type, rather than being recorded as a CUSTOM/PARTY_ID identifier the way a plain value string would be")
	void createLabelMoveEventRebuildsOriginalIdentifierType() {
		final var municipalityId = "2281";
		final var labelId = randomUUID().toString();
		final var identifier = Identifier.create().withType(AD_ACCOUNT).withValue("joe01doe");
		final var startedBy = identifier.toHeaderValue();

		service.createLabelMoveEvent(municipalityId, labelId, startedBy, "message");

		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(labelId), eventCaptor.capture());

		assertThat(eventCaptor.getValue().getExecutingUser())
			.satisfies(eu -> {
				assertThat(eu.getValue()).isEqualTo("joe01doe");
				assertThat(eu.getType()).isEqualTo(AD_USER);
			});
	}

	@Test
	void createLabelMoveEventSwallowsClientException() {
		final var municipalityId = "2281";
		final var labelId = randomUUID().toString();

		when(eventLogClientMock.createEvent(any(), any(), any())).thenThrow(new RuntimeException("boom"));

		service.createLabelMoveEvent(municipalityId, labelId, "joe01doe", "message");

		verify(eventLogClientMock).createEvent(eq(municipalityId), eq(labelId), any());
	}
}
