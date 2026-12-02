package se.sundsvall.supportmanagement.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.supportmanagement.api.model.metadata.AttachmentPurpose;
import se.sundsvall.supportmanagement.api.model.metadata.Category;
import se.sundsvall.supportmanagement.api.model.metadata.ContactReason;
import se.sundsvall.supportmanagement.api.model.metadata.DecisionOutcome;
import se.sundsvall.supportmanagement.api.model.metadata.ExternalIdType;
import se.sundsvall.supportmanagement.api.model.metadata.Label;
import se.sundsvall.supportmanagement.api.model.metadata.MeasureType;
import se.sundsvall.supportmanagement.api.model.metadata.NoteCategory;
import se.sundsvall.supportmanagement.api.model.metadata.ResolutionCode;
import se.sundsvall.supportmanagement.api.model.metadata.Role;
import se.sundsvall.supportmanagement.api.model.metadata.StatementOutcome;
import se.sundsvall.supportmanagement.api.model.metadata.Status;
import se.sundsvall.supportmanagement.api.model.metadata.Type;
import se.sundsvall.supportmanagement.config.JobProperties;
import se.sundsvall.supportmanagement.integration.db.AttachmentPurposeRepository;
import se.sundsvall.supportmanagement.integration.db.AttachmentRepository;
import se.sundsvall.supportmanagement.integration.db.CategoryRepository;
import se.sundsvall.supportmanagement.integration.db.ContactReasonRepository;
import se.sundsvall.supportmanagement.integration.db.DecisionOutcomeRepository;
import se.sundsvall.supportmanagement.integration.db.ErrandsRepository;
import se.sundsvall.supportmanagement.integration.db.ExternalIdTypeRepository;
import se.sundsvall.supportmanagement.integration.db.MeasureTypeRepository;
import se.sundsvall.supportmanagement.integration.db.MetadataLabelRepository;
import se.sundsvall.supportmanagement.integration.db.NoteCategoryRepository;
import se.sundsvall.supportmanagement.integration.db.PhaseRepository;
import se.sundsvall.supportmanagement.integration.db.ResolutionCodeRepository;
import se.sundsvall.supportmanagement.integration.db.RoleRepository;
import se.sundsvall.supportmanagement.integration.db.StatementOutcomeRepository;
import se.sundsvall.supportmanagement.integration.db.StatusRepository;
import se.sundsvall.supportmanagement.integration.db.ValidationRepository;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentPurposeEntity;
import se.sundsvall.supportmanagement.integration.db.model.CategoryEntity;
import se.sundsvall.supportmanagement.integration.db.model.ContactReasonEntity;
import se.sundsvall.supportmanagement.integration.db.model.DecisionOutcomeEntity;
import se.sundsvall.supportmanagement.integration.db.model.ExternalIdTypeEntity;
import se.sundsvall.supportmanagement.integration.db.model.MeasureTypeEntity;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteCategoryEntity;
import se.sundsvall.supportmanagement.integration.db.model.ResolutionCodeEntity;
import se.sundsvall.supportmanagement.integration.db.model.RoleEntity;
import se.sundsvall.supportmanagement.integration.db.model.StatementOutcomeEntity;
import se.sundsvall.supportmanagement.integration.db.model.StatusEntity;
import se.sundsvall.supportmanagement.integration.db.model.TypeEntity;
import se.sundsvall.supportmanagement.integration.db.model.ValidationEntity;

import static java.util.Collections.emptyList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.supportmanagement.model.enums.EntityType.CATEGORY;

@ExtendWith(MockitoExtension.class)
class MetadataServiceTest {

	private static final String DEFAULT_SORT = "sortOrder";

	@Mock
	private CategoryRepository categoryRepositoryMock;

	@Mock
	private ErrandsRepository errandsRepositoryMock;

	@Mock
	private ExternalIdTypeRepository externalIdTypeRepositoryMock;

	@Mock
	private MeasureTypeRepository measureTypeRepositoryMock;

	@Mock
	private AttachmentPurposeRepository attachmentPurposeRepositoryMock;

	@Mock
	private AttachmentRepository attachmentRepositoryMock;

	@Mock
	private DecisionOutcomeRepository decisionOutcomeRepositoryMock;

	@Mock
	private StatementOutcomeRepository statementOutcomeRepositoryMock;

	@Mock
	private ResolutionCodeRepository resolutionCodeRepositoryMock;

	@Mock
	private NoteCategoryRepository noteCategoryRepositoryMock;

	@Mock
	private MetadataLabelRepository metadataLabelRepositoryMock;

	@Mock
	private RoleRepository roleRepositoryMock;

	@Mock
	private StatusRepository statusRepositoryMock;

	@Mock
	private ValidationRepository validationRepositoryMock;

	@Mock
	private ContactReasonRepository contactReasonRepositoryMock;

	@Mock
	private PhaseRepository phaseRepositoryMock;

	@Mock
	private JobProperties jobPropertiesMock;

	@Mock
	private LabelClassificationService labelClassificationServiceMock;

	@InjectMocks
	private MetadataService metadataService;

	// =================================================================
	// Status tests
	// =================================================================

	@Test
	void createStatus() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var name = "name";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var status = Status.create().withName(name);

		// Mock
		when(statusRepositoryMock.save(any())).thenReturn(StatusEntity.create().withId(id).withName(name));

		// Call
		assertThat(metadataService.createStatus(namespace, municipalityId, status)).isEqualTo(id);

		// Verifications
		verify(statusRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(statusRepositoryMock).save(any());
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	@Test
	void createExistingStatus() {
		// Setup
		final var name = "name";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var status = Status.create().withName(name);

		// Mock
		when(statusRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.createStatus(namespace, municipalityId, status));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(e.getMessage()).isEqualTo("Bad Request: Status 'name' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(statusRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(statusRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	@Test
	void getStatus() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(statusRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(statusRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(StatusEntity.create().withId(id).withName("name"));

		// Call
		final var status = metadataService.getStatus(namespace, municipalityId, id);

		// Verifications
		assertThat(status.getName()).isEqualTo("name");
		verify(statusRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(statusRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(statusRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	@Test
	void getNonExistingStatus() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.getStatus(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Status '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(statusRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(statusRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	@Test
	void findStatuses() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var statusEntityList = List.of(
			StatusEntity.create().withName("STATUS_3"),
			StatusEntity.create().withName("STATUS_1"),
			StatusEntity.create().withName("STATUS_2"));

		// Mock
		when(statusRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(statusEntityList);

		// Call
		final var result = metadataService.findStatuses(namespace, municipalityId, Sort.unsorted());

		// Verifications
		assertThat(result).hasSize(3).extracting(Status::getName).containsExactly("STATUS_3", "STATUS_1", "STATUS_2");
		verify(statusRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	@Test
	void findStatusesWhenSortIsNull() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var statusEntityList = List.of(StatusEntity.create().withName("STATUS_1"));

		// Mock
		when(statusRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(statusEntityList);

		// Call
		final var result = metadataService.findStatuses(namespace, municipalityId, null);

		// Verifications
		assertThat(result).hasSize(1);
		verify(statusRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	@Test
	void deleteStatus() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(statusRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(true);

		// Call
		metadataService.deleteStatus(namespace, municipalityId, id);

		// Verifications
		verify(statusRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(statusRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	@Test
	void deleteNonExistingStatus() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.deleteStatus(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Status '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(statusRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(statusRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	@Test
	void updateExistingStatus() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		final var entity = StatusEntity.create()
			.withId(id)
			.withName("existing_status")
			.withDisplayName("existing_display")
			.withExternalDisplayName("existing_external");

		final var status = Status.create()
			.withName("name")
			.withDisplayName("displayName")
			.withExternalDisplayName("externalDisplayName");

		// Mock
		when(statusRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(statusRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(statusRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var response = metadataService.updateStatus(namespace, municipalityId, id, status);

		// Assertions and verifications
		assertThat(response.getName()).isEqualTo("name");
		assertThat(response.getDisplayName()).isEqualTo("displayName");
		assertThat(response.getExternalDisplayName()).isEqualTo("externalDisplayName");
		verify(statusRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(statusRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(statusRepositoryMock).save(entity);
		verifyNoMoreInteractions(statusRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	@Test
	void updateNonExistingStatus() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var status = Status.create();

		// Mock
		when(statusRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(false);

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateStatus(namespace, municipalityId, id, status));

		// Assertions and verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(exception.getMessage()).isEqualTo("Not Found: Status '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(statusRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(statusRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, roleRepositoryMock);
	}

	// =================================================================
	// Role tests
	// =================================================================

	@Test
	void createRole() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var name = "name";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var role = Role.create().withName(name);

		// Mock
		when(roleRepositoryMock.save(any())).thenReturn(RoleEntity.create().withId(id).withName(name));

		// Call
		assertThat(metadataService.createRole(namespace, municipalityId, role)).isEqualTo(id);

		// Verifications
		verify(roleRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(roleRepositoryMock).save(any());
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void createExistingRole() {
		// Setup
		final var name = "name";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var role = Role.create().withName(name);

		// Mock
		when(roleRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.createRole(namespace, municipalityId, role));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(e.getMessage()).isEqualTo("Bad Request: Role 'name' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(roleRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(roleRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void getRole() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(roleRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(roleRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(RoleEntity.create().withId(id).withName("name"));

		// Call
		final var role = metadataService.getRole(namespace, municipalityId, id);

		// Verifications
		assertThat(role.getName()).isEqualTo("name");
		verify(roleRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(roleRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(roleRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void getNonExistingRole() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.getRole(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Role '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(roleRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(roleRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void findRoles() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var roleEntityList = List.of(
			RoleEntity.create().withName("ROLE_3"),
			RoleEntity.create().withName("ROLE_1"),
			RoleEntity.create().withName("ROLE_2"));

		// Mock
		when(roleRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(roleEntityList);

		// Call
		final var result = metadataService.findRoles(namespace, municipalityId, Sort.unsorted());

		// Verifications
		assertThat(result).hasSize(3).extracting(Role::getName).containsExactly("ROLE_3", "ROLE_1", "ROLE_2");
		verify(roleRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void findRolesWhenSortIsNull() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var roleEntityList = List.of(RoleEntity.create().withName("ROLE_1"));

		// Mock
		when(roleRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(roleEntityList);

		// Call
		final var result = metadataService.findRoles(namespace, municipalityId, null);

		// Verifications
		assertThat(result).hasSize(1);
		verify(roleRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	@Test
	void deleteRole() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(roleRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(true);

		// Call
		metadataService.deleteRole(namespace, municipalityId, id);

		// Verifications
		verify(roleRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(roleRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void deleteNonExistingRole() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.deleteRole(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Role '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(roleRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(roleRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void updateExistingRole() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		final var entity = RoleEntity.create()
			.withId(id)
			.withName("existing_role")
			.withDisplayName("existing_display");

		final var role = Role.create()
			.withName("name")
			.withDisplayName("displayName");

		// Mock
		when(roleRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(roleRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(roleRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var response = metadataService.updateRole(namespace, municipalityId, id, role);

		// Assertions and verifications
		assertThat(response.getName()).isEqualTo("name");
		assertThat(response.getDisplayName()).isEqualTo("displayName");
		verify(roleRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(roleRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(roleRepositoryMock).save(entity);
		verifyNoMoreInteractions(roleRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void updateNonExistingRole() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var role = Role.create();

		// Mock
		when(roleRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(false);

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateRole(namespace, municipalityId, id, role));

		// Assertions and verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(exception.getMessage()).isEqualTo("Not Found: Role '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(roleRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(roleRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	// =================================================================
	// Category tests
	// ================================================================

	@Test
	void createCategory() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var name = "name";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var category = Category.create().withName(name);

		// Mock
		when(categoryRepositoryMock.save(any())).thenReturn(CategoryEntity.create().withId(id).withName(name));

		// Call
		assertThat(metadataService.createCategory(namespace, municipalityId, category)).isEqualTo(id);

		// Verifications
		verify(categoryRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(categoryRepositoryMock).save(any());
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void createExistingCategory() {

		// Setup
		final var name = "name";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var category = Category.create().withName(name);

		// Mock
		when(categoryRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.createCategory(namespace, municipalityId, category));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(e.getMessage()).isEqualTo("Bad Request: Category 'name' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(categoryRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(categoryRepositoryMock);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);

	}

	// =================================================================
	// ExternalIdType tests
	// ================================================================

	@Test
	void getCategory() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(categoryRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(categoryRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(CategoryEntity.create().withId(id).withName("name"));

		// Call
		final var category = metadataService.getCategory(namespace, municipalityId, id);

		// Verifications
		assertThat(category.getName()).isEqualTo("name");
		verify(categoryRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(categoryRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(categoryRepositoryMock);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void getNonExistingCategory() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.getCategory(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Category '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(categoryRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(categoryRepositoryMock);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void deleteCategory() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(categoryRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(true);

		// Call
		metadataService.deleteCategory(namespace, municipalityId, id);

		// Verifications
		verify(categoryRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(categoryRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void deleteNonExistingCategory() {

		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.deleteCategory(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Category '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(categoryRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(categoryRepositoryMock);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void updateExistingCategory() {
		// Setup
		final var id = "b82bd8ac-1507-4d9a-958d-369261eecc15";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		final var entity = CategoryEntity.create()
			.withId(id)
			.withName("existing_category")
			.withTypes(List.of(TypeEntity.create().withName("EXISTING_TYPE_1"), TypeEntity.create().withName("EXISTING_TYPE_2")));

		final var category = Category.create().withName("name").withDisplayName("displayName").withTypes(List.of(
			Type.create().withName("TYPE_1").withDisplayName("Type-1"),
			Type.create().withName("TYPE_2").withDisplayName("Type-2"),
			Type.create().withName("TYPE_3").withDisplayName("Type-3"),
			Type.create().withName("TYPE_4").withDisplayName("Type-4")));

		// Mock
		when(categoryRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(categoryRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(categoryRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var response = metadataService.updateCategory(namespace, municipalityId, id, category);

		// Assertions and verifications
		assertThat(response.getName()).isEqualTo("name");
		assertThat(response.getDisplayName()).isEqualTo("displayName");
		assertThat(response.getTypes()).hasSize(4).extracting(Type::getName).containsExactly("TYPE_1", "TYPE_2", "TYPE_3", "TYPE_4");
		verify(categoryRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(categoryRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(categoryRepositoryMock).save(entity);
		verifyNoMoreInteractions(categoryRepositoryMock);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void updateNonExistingCategory() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var category = Category.create();

		// Mock
		when(categoryRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(false);

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateCategory(namespace, municipalityId, id, category));

		// Assertions and verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(exception.getTitle()).isEqualTo(NOT_FOUND.getReasonPhrase());
		assertThat(exception.getMessage()).isEqualTo("Not Found: Category '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(categoryRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(categoryRepositoryMock);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void findCategories() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var categoryEntityList = List.of(
			CategoryEntity.create().withName("CATEGORY_2").withDisplayName("Category-2"),
			CategoryEntity.create().withName("CATEGORY_4"),
			CategoryEntity.create().withName("CATEGORY_3").withDisplayName("Category-3"),
			CategoryEntity.create().withName("CATEGORY_1").withDisplayName("Category-1"));

		// Mock
		when(categoryRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(categoryEntityList);

		// Call
		final var result = metadataService.findCategories(namespace, municipalityId, Sort.unsorted());

		// Verifications
		assertThat(result).hasSize(4).extracting(Category::getName).containsExactly("CATEGORY_2", "CATEGORY_4", "CATEGORY_3", "CATEGORY_1");
		verify(categoryRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void findCategoriesWhenSortIsNull() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var categoryEntityList = List.of(CategoryEntity.create().withName("CATEGORY_1").withDisplayName("Category-1"));

		// Mock
		when(categoryRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(categoryEntityList);

		// Call
		final var result = metadataService.findCategories(namespace, municipalityId, null);

		// Verifications
		assertThat(result).hasSize(1);
		verify(categoryRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	@Test
	void findTypesForCategory() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var category = "CATEGORY_2";
		final var categoryEntityList = List.of(
			CategoryEntity.create().withName("CATEGORY_1").withTypes(List.of(TypeEntity.create().withName("TYPE_1"), TypeEntity.create().withName("TYPE_2"))),
			CategoryEntity.create().withName(category).withTypes(List.of(
				TypeEntity.create().withName("TYPE_5").withDisplayName("Type-5"),
				TypeEntity.create().withName("TYPE_6"),
				TypeEntity.create().withName("TYPE_3").withDisplayName("Type-3"),
				TypeEntity.create().withName("TYPE_4").withDisplayName("Type-4"))));

		// Mock
		when(categoryRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(categoryEntityList);

		// Call
		final var result = metadataService.findTypes(namespace, municipalityId, category);

		// Verifications
		assertThat(result).hasSize(4).extracting(Type::getName).containsExactly("TYPE_6", "TYPE_3", "TYPE_4", "TYPE_5");
		verify(categoryRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void findTypesByCategoryId() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var entity = CategoryEntity.create().withId(id).withName("CATEGORY_2").withTypes(List.of(
			TypeEntity.create().withName("TYPE_5").withDisplayName("Type-5"),
			TypeEntity.create().withName("TYPE_6"),
			TypeEntity.create().withName("TYPE_3").withDisplayName("Type-3"),
			TypeEntity.create().withName("TYPE_4").withDisplayName("Type-4")));

		// Mock
		when(categoryRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(categoryRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);

		// Call
		final var result = metadataService.findTypesByCategoryId(namespace, municipalityId, id);

		// Verifications
		assertThat(result).hasSize(4).extracting(Type::getName).containsExactly("TYPE_6", "TYPE_3", "TYPE_4", "TYPE_5");
		verify(categoryRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(categoryRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	@Test
	void findTypesByCategoryIdNotFound() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.findTypesByCategoryId(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Category '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(categoryRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(categoryRepositoryMock);
		verifyNoInteractions(statusRepositoryMock, externalIdTypeRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock, validationRepositoryMock);
	}

	// =================================================================
	// ExternalIdType tests
	// ================================================================

	@Test
	void createExternalIdType() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var name = "name";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var externalIdType = ExternalIdType.create().withName(name);

		// Mock
		when(externalIdTypeRepositoryMock.save(any())).thenReturn(ExternalIdTypeEntity.create().withId(id).withName(name));

		// Call
		assertThat(metadataService.createExternalIdType(namespace, municipalityId, externalIdType)).isEqualTo(id);

		// Verifications
		verify(externalIdTypeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(externalIdTypeRepositoryMock).save(any());
		verifyNoInteractions(categoryRepositoryMock, statusRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	@Test
	void createExistingExternalIdType() {
		// Setup
		final var name = "name";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var externalIdType = ExternalIdType.create().withName(name);

		// Mock
		when(externalIdTypeRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.createExternalIdType(namespace, municipalityId, externalIdType));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(e.getMessage()).isEqualTo("Bad Request: ExternalIdType 'name' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(externalIdTypeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(externalIdTypeRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, statusRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	@Test
	void getExternalIdType() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(externalIdTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(externalIdTypeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(ExternalIdTypeEntity.create().withId(id).withName("name"));

		// Call
		final var status = metadataService.getExternalIdType(namespace, municipalityId, id);

		// Verifications
		assertThat(status.getName()).isEqualTo("name");
		verify(externalIdTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(externalIdTypeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(externalIdTypeRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, statusRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	@Test
	void getNonExistingExternalIdType() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.getExternalIdType(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: ExternalIdType '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(externalIdTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(externalIdTypeRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, statusRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	@Test
	void findExternalIdTypes() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var externalIdTypeEntityList = List.of(
			ExternalIdTypeEntity.create().withName("EXTERNALIDTYPE-3"),
			ExternalIdTypeEntity.create().withName("EXTERNALIDTYPE-1"),
			ExternalIdTypeEntity.create().withName("EXTERNALIDTYPE-2"));

		// Mock
		when(externalIdTypeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(externalIdTypeEntityList);

		// Call
		final var result = metadataService.findExternalIdTypes(namespace, municipalityId, Sort.unsorted());

		// Verifications
		assertThat(result).hasSize(3).extracting(ExternalIdType::getName).containsExactly("EXTERNALIDTYPE-3", "EXTERNALIDTYPE-1", "EXTERNALIDTYPE-2");
		verify(externalIdTypeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verifyNoInteractions(statusRepositoryMock, categoryRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	@Test
	void findExternalIdTypesWhenSortIsNull() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var externalIdTypeEntityList = List.of(ExternalIdTypeEntity.create().withName("EXTERNALIDTYPE-1"));

		// Mock
		when(externalIdTypeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(externalIdTypeEntityList);

		// Call
		final var result = metadataService.findExternalIdTypes(namespace, municipalityId, null);

		// Verifications
		assertThat(result).hasSize(1);
		verify(externalIdTypeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	@Test
	void deleteExternalIdType() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(externalIdTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(true);

		// Call
		metadataService.deleteExternalIdType(namespace, municipalityId, id);

		// Verifications
		verify(externalIdTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(externalIdTypeRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoInteractions(categoryRepositoryMock, statusRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	@Test
	void deleteNonExistingExternalIdType() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.deleteExternalIdType(namespace, municipalityId, id));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: ExternalIdType '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(externalIdTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(externalIdTypeRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, statusRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	@Test
	void updateExistingExternalIdType() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		final var entity = ExternalIdTypeEntity.create()
			.withId(id)
			.withName("existing_name")
			.withDisplayName("existing_display");

		final var externalIdType = ExternalIdType.create()
			.withName("name")
			.withDisplayName("displayName");

		// Mock
		when(externalIdTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(externalIdTypeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(externalIdTypeRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var response = metadataService.updateExternalIdType(namespace, municipalityId, id, externalIdType);

		// Assertions and verifications
		assertThat(response.getName()).isEqualTo("name");
		assertThat(response.getDisplayName()).isEqualTo("displayName");
		verify(externalIdTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(externalIdTypeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(externalIdTypeRepositoryMock).save(entity);
		verifyNoMoreInteractions(externalIdTypeRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, statusRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	@Test
	void updateNonExistingExternalIdType() {
		// Setup
		final var id = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var externalIdType = ExternalIdType.create();

		// Mock
		when(externalIdTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(false);

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateExternalIdType(namespace, municipalityId, id, externalIdType));

		// Assertions and verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(exception.getMessage()).isEqualTo("Not Found: ExternalIdType '%s' is not present in namespace 'namespace' for municipalityId 'municipalityId'".formatted(id));
		verify(externalIdTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(externalIdTypeRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, statusRepositoryMock, validationRepositoryMock, metadataLabelRepositoryMock, roleRepositoryMock);
	}

	// =================================================================
	// Label tests
	// =================================================================

	@Test
	void createLabels() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var label = Label.create().withResourceName("name");

		// Call
		metadataService.createLabels(namespace, municipalityId, List.of(label));

		// Verifications
		verify(metadataLabelRepositoryMock).saveAll(any());
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void updateLabels() {
		// Setup — all existing labels are kept (no removals)
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var labelId = "label-id";
		final var label = Label.create().withId(labelId).withResourceName("name").withClassification("updated_class").withDisplayName("Updated");
		final var existingEntity = MetadataLabelEntity.create().withId(labelId).withResourceName("name").withClassification("old_class").withDisplayName("Old")
			.withMunicipalityId(municipalityId).withNamespace(namespace);

		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityId(namespace, municipalityId)).thenReturn(List.of(existingEntity));
		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId))
			.thenReturn(new ArrayList<>(List.of(existingEntity)));

		metadataService.updateLabels(namespace, municipalityId, List.of(label));

		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityId(namespace, municipalityId);
		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId);
		verify(metadataLabelRepositoryMock).flush();
		verify(metadataLabelRepositoryMock).saveAll(any());
		verifyNoInteractions(errandsRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void updateLabelsNoExistingLabels() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var labels = List.of(Label.create().withResourceName("name"));
		// Mock
		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityId(namespace, municipalityId)).thenReturn(emptyList());
		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.updateLabels(namespace, municipalityId, labels));
		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Labels are not present in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityId(namespace, municipalityId);
		verifyNoMoreInteractions(metadataLabelRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void updateLabelsDeletesRemovedRootLabel() {
		// Setup: two existing root labels, incoming request only has one — the other should be deleted
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var keepId = "keep-id";
		final var deleteId = "delete-id";
		final var keepLabel = Label.create().withId(keepId).withResourceName("keep");
		final var existingKeep = MetadataLabelEntity.create().withId(keepId).withResourceName("keep")
			.withMunicipalityId(municipalityId).withNamespace(namespace);
		final var existingDelete = MetadataLabelEntity.create().withId(deleteId).withResourceName("delete")
			.withMunicipalityId(municipalityId).withNamespace(namespace);

		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityId(namespace, municipalityId)).thenReturn(List.of(existingKeep, existingDelete));
		when(errandsRepositoryMock.existsByLabelsMetadataLabelIdIn(any())).thenReturn(false);
		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId))
			.thenReturn(new ArrayList<>(List.of(existingKeep, existingDelete)));

		metadataService.updateLabels(namespace, municipalityId, List.of(keepLabel));

		verify(errandsRepositoryMock).existsByLabelsMetadataLabelIdIn(any());
		verify(metadataLabelRepositoryMock).deleteById(deleteId);
		verify(metadataLabelRepositoryMock, never()).deleteById(keepId);
		verify(metadataLabelRepositoryMock).flush();
		verify(metadataLabelRepositoryMock).saveAll(any());
	}

	@Test
	void updateLabelsDeletesRemovedChildLabel() {
		// Setup: existing root with two children, incoming request only has one child — the other child should be removed
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var rootId = "root-id";
		final var keepChildId = "keep-child-id";
		final var deleteChildId = "delete-child-id";

		final var keepChildLabel = Label.create().withId(keepChildId).withResourceName("keep_child");
		final var rootLabel = Label.create().withId(rootId).withResourceName("root").withLabels(List.of(keepChildLabel));

		final var existingKeepChild = MetadataLabelEntity.create().withId(keepChildId).withResourceName("keep_child")
			.withMunicipalityId(municipalityId).withNamespace(namespace);
		final var existingDeleteChild = MetadataLabelEntity.create().withId(deleteChildId).withResourceName("delete_child")
			.withMunicipalityId(municipalityId).withNamespace(namespace);
		final var existingRoot = MetadataLabelEntity.create().withId(rootId).withResourceName("root")
			.withMunicipalityId(municipalityId).withNamespace(namespace)
			.withMetadataLabels(new ArrayList<>(List.of(existingKeepChild, existingDeleteChild)));

		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityId(namespace, municipalityId)).thenReturn(List.of(existingRoot, existingKeepChild, existingDeleteChild));
		when(errandsRepositoryMock.existsByLabelsMetadataLabelIdIn(any())).thenReturn(false);
		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId))
			.thenReturn(new ArrayList<>(List.of(existingRoot)));

		metadataService.updateLabels(namespace, municipalityId, List.of(rootLabel));

		// Root is not deleted — child removal handled by updateMetadataLabelEntities + orphanRemoval
		verify(errandsRepositoryMock).existsByLabelsMetadataLabelIdIn(any());
		verify(metadataLabelRepositoryMock, never()).deleteById(any());
		verify(metadataLabelRepositoryMock).flush();
		verify(metadataLabelRepositoryMock).saveAll(any());
		// Verify the deleted child was removed from the root's children list
		assertThat(existingRoot.getMetadataLabels()).hasSize(1);
		assertThat(existingRoot.getMetadataLabels().getFirst().getId()).isEqualTo(keepChildId);
	}

	@Test
	void updateLabelsBlockedByReferencedErrand() {
		// Setup: trying to remove a label that is referenced by an errand
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var keepId = "keep-id";
		final var referencedId = "referenced-id";
		final var keepLabel = Label.create().withId(keepId).withResourceName("keep");

		final var existingKeep = MetadataLabelEntity.create().withId(keepId).withResourceName("keep")
			.withMunicipalityId(municipalityId).withNamespace(namespace);
		final var existingReferenced = MetadataLabelEntity.create().withId(referencedId).withResourceName("referenced")
			.withMunicipalityId(municipalityId).withNamespace(namespace);

		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityId(namespace, municipalityId)).thenReturn(List.of(existingKeep, existingReferenced));
		when(errandsRepositoryMock.existsByLabelsMetadataLabelIdIn(any())).thenReturn(true);

		// Call — should throw because referencedId is used by an errand
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.updateLabels(namespace, municipalityId, List.of(keepLabel)));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(e.getMessage()).contains("Cannot delete labels with ids");
		assertThat(e.getMessage()).contains(referencedId);
		verify(errandsRepositoryMock).existsByLabelsMetadataLabelIdIn(any());
		verifyNoMoreInteractions(errandsRepositoryMock);
	}

	@Test
	void updateLabelsBlockedByReferencedChildErrand() {
		// Setup: trying to remove a child label that is referenced by an errand
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var rootId = "root-id";
		final var keepChildId = "keep-child-id";
		final var referencedChildId = "referenced-child-id";

		final var keepChildLabel = Label.create().withId(keepChildId).withResourceName("keep-child");
		final var rootLabel = Label.create().withId(rootId).withResourceName("root").withLabels(List.of(keepChildLabel));

		final var existingRoot = MetadataLabelEntity.create().withId(rootId).withResourceName("root")
			.withMunicipalityId(municipalityId).withNamespace(namespace);
		final var existingKeepChild = MetadataLabelEntity.create().withId(keepChildId).withResourceName("keep-child")
			.withMunicipalityId(municipalityId).withNamespace(namespace);
		final var existingReferencedChild = MetadataLabelEntity.create().withId(referencedChildId).withResourceName("referenced-child")
			.withMunicipalityId(municipalityId).withNamespace(namespace);

		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityId(namespace, municipalityId)).thenReturn(List.of(existingRoot, existingKeepChild, existingReferencedChild));
		when(errandsRepositoryMock.existsByLabelsMetadataLabelIdIn(any())).thenReturn(true);

		// Call — should throw because referencedChildId is used by an errand
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.updateLabels(namespace, municipalityId, List.of(rootLabel)));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(e.getMessage()).contains("Cannot delete labels with ids");
		assertThat(e.getMessage()).contains(referencedChildId);
		verify(errandsRepositoryMock).existsByLabelsMetadataLabelIdIn(any());
		verifyNoMoreInteractions(errandsRepositoryMock);
	}

	@Test
	void getLabels() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId)).thenReturn(List.of(MetadataLabelEntity.create().withClassification("subtype")));
		when(labelClassificationServiceMock.getClassificationDisplayNames(namespace, municipalityId)).thenReturn(Map.of("subtype", "Undertyp"));

		// Call
		final var labels = metadataService.findLabels(namespace, municipalityId);

		// Verifications
		assertThat(labels.getLabelStructure()).hasSize(1);
		assertThat(labels.getLabelStructure().getFirst().getClassificationDisplayName()).isEqualTo("Undertyp");

		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId);
		verify(labelClassificationServiceMock).getClassificationDisplayNames(namespace, municipalityId);
		verifyNoMoreInteractions(metadataLabelRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void getNonExistingLabels() {
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId)).thenReturn(emptyList());

		// Call
		final var result = metadataService.findLabels(namespace, municipalityId);

		// Verifications
		assertThat(result).isNull();

		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId);
		verifyNoInteractions(labelClassificationServiceMock);
		verifyNoMoreInteractions(metadataLabelRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void deleteLabels() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Mock
		when(metadataLabelRepositoryMock.existsByNamespaceAndMunicipalityId(namespace, municipalityId)).thenReturn(true);
		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId)).thenReturn(List.of(
			MetadataLabelEntity.create().withId("id-1"),
			MetadataLabelEntity.create().withId("id-2"),
			MetadataLabelEntity.create().withId("id-3")));

		// Call
		metadataService.deleteLabels(namespace, municipalityId);

		// Verifications
		verify(metadataLabelRepositoryMock).existsByNamespaceAndMunicipalityId(namespace, municipalityId);
		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId);
		verify(metadataLabelRepositoryMock).deleteById("id-1");
		verify(metadataLabelRepositoryMock).deleteById("id-2");
		verify(metadataLabelRepositoryMock).deleteById("id-3");
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void deleteNonExistingLabels() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		// Call
		final var e = assertThrows(ThrowableProblem.class, () -> metadataService.deleteLabels(namespace, municipalityId));

		// Verifications
		assertThat(e.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(e.getMessage()).isEqualTo("Not Found: Labels are not present in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(metadataLabelRepositoryMock).existsByNamespaceAndMunicipalityId(namespace, municipalityId);
		verifyNoMoreInteractions(metadataLabelRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void patternToLabelsReturnsMatches() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var patterns = List.of("path/TO/resource/**", "path/other/**");

		final var entity1 = MetadataLabelEntity.create().withResourcePath("path/to/resource/file1");
		final var entity2 = MetadataLabelEntity.create().withResourcePath("path/to/resource");
		final var entity3 = MetadataLabelEntity.create().withResourcePath("path/other/resource/fileX");
		final var entity4 = MetadataLabelEntity.create().withResourcePath("path/some/resource/fileX");
		final var dbResults = List.of(entity1, entity2, entity3, entity4);

		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityId(namespace, municipalityId))
			.thenReturn(dbResults);

		// Call
		final var result = metadataService.patternToLabels(namespace, municipalityId, Map.of("group", patterns));

		// Verifications
		assertThat(result.get("group")).hasSize(3).containsExactlyInAnyOrder(entity1, entity2, entity3);
		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityId(namespace, municipalityId);
		verifyNoMoreInteractions(metadataLabelRepositoryMock);
		verifyNoInteractions(categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock, validationRepositoryMock, statusRepositoryMock);
	}

	@Test
	void patternToLabelsReadsTheLabelsOnceForEveryGroup() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";

		final var entity1 = MetadataLabelEntity.create().withResourcePath("path/to/resource/file1");
		final var entity2 = MetadataLabelEntity.create().withResourcePath("path/other/resource/fileX");

		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityId(namespace, municipalityId))
			.thenReturn(List.of(entity1, entity2));

		// Call
		final var result = metadataService.patternToLabels(namespace, municipalityId, Map.of(
			"first", List.of("path/to/**"),
			"second", List.of("path/other/**"),
			"third", List.of()));

		// Verifications - one read answers every group, so the groups cannot disagree with each other
		assertThat(result.get("first")).containsExactly(entity1);
		assertThat(result.get("second")).containsExactly(entity2);
		assertThat(result.get("third")).isEmpty();
		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityId(namespace, municipalityId);
		verifyNoMoreInteractions(metadataLabelRepositoryMock);
	}

	@Test
	void patternToLabelsWithoutPatternsNeverReads() {
		// Call
		final var result = metadataService.patternToLabels("namespace", "municipalityId", Map.of("first", List.<String>of(), "second", List.<String>of()));

		// Verifications
		assertThat(result).containsOnlyKeys("first", "second").allSatisfy((_, labels) -> assertThat(labels).isEmpty());
		verifyNoInteractions(metadataLabelRepositoryMock);
	}

	// =================================================================
	// ContactReason tests
	// =================================================================

	@Test
	void findContactReasonsWhenSortIsNull() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var contactReasonEntityList = List.of(ContactReasonEntity.create().withReason("CONTACTREASON-1"));

		// Mock
		when(contactReasonRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(contactReasonEntityList);

		// Call
		final var result = metadataService.findContactReasons(namespace, municipalityId, null);

		// Verifications
		assertThat(result).hasSize(1);
		verify(contactReasonRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	// =================================================================
	// Common tests
	// ================================================================

	@Test
	void findAll() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var statusEntityList = List.of(
			StatusEntity.create().withName("STATUS-1"),
			StatusEntity.create().withName("STATUS-2"),
			StatusEntity.create().withName("STATUS-3"));
		final var roleEntityList = List.of(
			RoleEntity.create().withName("ROLE-1"),
			RoleEntity.create().withName("ROLE-2"),
			RoleEntity.create().withName("ROLE-3"));
		final var typeEntityList = List.of(
			TypeEntity.create().withName("TYPE-1"),
			TypeEntity.create().withName("TYPE-2"),
			TypeEntity.create().withName("TYPE-3"));
		final var categoryEntityList = List.of(
			CategoryEntity.create().withName("CATEGORY-1").withTypes(typeEntityList),
			CategoryEntity.create().withName("CATEGORY-2").withTypes(typeEntityList),
			CategoryEntity.create().withName("CATEGORY-3").withTypes(typeEntityList));
		final var externalIdTypeEntityList = List.of(
			ExternalIdTypeEntity.create().withName("EXTERNALIDTYPE-1"),
			ExternalIdTypeEntity.create().withName("EXTERNALIDTYPE-2"));
		final var contactReasonEntityList = List.of(
			ContactReasonEntity.create().withReason("CONTACTREASON-1"),
			ContactReasonEntity.create().withReason("CONTACTREASON-2"));
		final var metadataLabelEntity = List.of(MetadataLabelEntity.create().withResourceName("LABEL-1"));
		final var noteCategoryEntityList = List.of(
			NoteCategoryEntity.create().withName("NOTECATEGORY-1"),
			NoteCategoryEntity.create().withName("NOTECATEGORY-2"));

		// Mock
		when(categoryRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(categoryEntityList);
		when(externalIdTypeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(externalIdTypeEntityList);
		when(metadataLabelRepositoryMock.findByNamespaceAndMunicipalityIdAndParentIsNull(any(), any())).thenReturn(metadataLabelEntity);
		when(statusRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(statusEntityList);
		when(roleRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(roleEntityList);
		when(measureTypeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(emptyList());
		when(contactReasonRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(contactReasonEntityList);
		when(phaseRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any())).thenReturn(emptyList());
		when(noteCategoryRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(noteCategoryEntityList);

		// Call
		final var result = metadataService.findAll(namespace, municipalityId);

		// Verifications
		assertThat(result).isNotNull();
		assertThat(result.getCategories()).hasSize(3).extracting(Category::getName).containsExactlyInAnyOrder("CATEGORY-1", "CATEGORY-2", "CATEGORY-3");
		result.getCategories().forEach(category -> assertThat(category.getTypes()).hasSize(3).extracting(Type::getName).containsExactlyInAnyOrder("TYPE-1", "TYPE-2", "TYPE-3"));
		assertThat(result.getExternalIdTypes()).hasSize(2).extracting(ExternalIdType::getName).containsExactlyInAnyOrder("EXTERNALIDTYPE-1", "EXTERNALIDTYPE-2");
		assertThat(result.getLabels().getLabelStructure()).hasSize(1).extracting(Label::getResourceName).containsExactly("LABEL-1");
		assertThat(result.getRoles()).hasSize(3).extracting(Role::getName).containsExactlyInAnyOrder("ROLE-1", "ROLE-2", "ROLE-3");
		assertThat(result.getMeasureTypes()).isEmpty();
		assertThat(result.getDecisionOutcomes()).isEmpty();
		assertThat(result.getStatementOutcomes()).isEmpty();
		assertThat(result.getResolutionCodes()).isEmpty();
		assertThat(result.getNoteCategories()).extracting(NoteCategory::getName).containsExactly("NOTECATEGORY-1", "NOTECATEGORY-2");
		assertThat(result.getStatuses()).hasSize(3).extracting(Status::getName).containsExactlyInAnyOrder("STATUS-1", "STATUS-2", "STATUS-3");
		assertThat(result.getContactReasons()).hasSize(2).extracting(ContactReason::getReason).containsExactlyInAnyOrder("CONTACTREASON-1", "CONTACTREASON-2");

		verify(categoryRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(externalIdTypeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(measureTypeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(decisionOutcomeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(statementOutcomeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(resolutionCodeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(noteCategoryRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(metadataLabelRepositoryMock).findByNamespaceAndMunicipalityIdAndParentIsNull(namespace, municipalityId);
		verify(roleRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(contactReasonRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verify(statusRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verifyNoInteractions(validationRepositoryMock);
	}

	@Test
	void isValidated() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var type = CATEGORY;
		final var validationEntity = ValidationEntity.create().withType(type).withValidated(true);

		// Mock
		when(validationRepositoryMock.findByNamespaceAndMunicipalityIdAndType(namespace, municipalityId, type)).thenReturn(Optional.of(validationEntity));

		// Call and assert
		assertThat(metadataService.isValidated(namespace, municipalityId, type)).isTrue();
		verify(validationRepositoryMock).findByNamespaceAndMunicipalityIdAndType(namespace, municipalityId, type);
		verifyNoInteractions(statusRepositoryMock, categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock);
	}

	@Test
	void isNotValidated() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var type = CATEGORY;
		final var validationEntity = ValidationEntity.create().withType(type);

		// Mock
		when(validationRepositoryMock.findByNamespaceAndMunicipalityIdAndType(namespace, municipalityId, type)).thenReturn(Optional.of(validationEntity));

		// Call and assert
		assertThat(metadataService.isValidated(namespace, municipalityId, type)).isFalse();
		verify(validationRepositoryMock).findByNamespaceAndMunicipalityIdAndType(namespace, municipalityId, type);
		verifyNoInteractions(statusRepositoryMock, categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock);
	}

	@Test
	void typeIsNotPresentInResult() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var type = CATEGORY;

		// Mock
		when(validationRepositoryMock.findByNamespaceAndMunicipalityIdAndType(namespace, municipalityId, type)).thenReturn(Optional.empty());

		// Call and assert
		assertThat(metadataService.isValidated(namespace, municipalityId, type)).isFalse();
		verify(validationRepositoryMock).findByNamespaceAndMunicipalityIdAndType(namespace, municipalityId, type);
		verifyNoInteractions(statusRepositoryMock, categoryRepositoryMock, externalIdTypeRepositoryMock, roleRepositoryMock);
	}

	// =================================================================
	// Phase tests
	// =================================================================

	@Test
	void createPhase() {
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var phase = new se.sundsvall.supportmanagement.api.model.metadata.Phase();
		phase.setName("INVESTIGATION");

		when(phaseRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(any(), any(), any())).thenReturn(false);
		when(phaseRepositoryMock.save(any())).thenAnswer(invocation -> {
			final var entity = (se.sundsvall.supportmanagement.integration.db.model.PhaseEntity) invocation.getArgument(0);
			entity.setId("generated-id");
			return entity;
		});

		final var result = metadataService.createPhase(namespace, municipalityId, phase);

		assertThat(result).isEqualTo("generated-id");
		verify(phaseRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, "INVESTIGATION");
		verify(phaseRepositoryMock).save(any());
	}

	@Test
	void createPhaseAlreadyExists() {
		when(phaseRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(any(), any(), any())).thenReturn(true);

		final var phase = new se.sundsvall.supportmanagement.api.model.metadata.Phase();
		phase.setName("EXISTING");

		assertThrows(ThrowableProblem.class, () -> metadataService.createPhase("namespace", "municipalityId", phase));
	}

	@Test
	void getPhase() {
		final var phaseEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create()
			.withId("phase-id").withName("PHASE").withDisplayName("Fas").withNamespace("namespace").withMunicipalityId("municipalityId");
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(java.util.Optional.of(phaseEntity));

		final var result = metadataService.getPhase("namespace", "municipalityId", "phase-id");

		assertThat(result).isNotNull();
		assertThat(result.getId()).isEqualTo("phase-id");
		assertThat(result.getName()).isEqualTo("PHASE");
	}

	@Test
	void getPhaseNotFound() {
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(java.util.Optional.empty());

		assertThrows(ThrowableProblem.class, () -> metadataService.getPhase("namespace", "municipalityId", "phaseId"));
	}

	@Test
	void findPhasesReturnsEmptyList() {
		when(phaseRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any())).thenReturn(emptyList());

		assertThat(metadataService.findPhases("namespace", "municipalityId")).isEmpty();
		verify(phaseRepositoryMock).findAllByNamespaceAndMunicipalityId("namespace", "municipalityId");
	}

	@Test
	void findPhasesReturnsSortedList() {
		final var phase1 = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create().withId("1").withName("B").withPhaseOrder(2);
		final var phase2 = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create().withId("2").withName("A").withPhaseOrder(1);
		when(phaseRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any())).thenReturn(List.of(phase1, phase2));

		final var result = metadataService.findPhases("namespace", "municipalityId");

		assertThat(result).hasSize(2);
		assertThat(result.getFirst().getName()).isEqualTo("A");
	}

	@Test
	void patchPhase() {
		final var phaseEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create()
			.withId("phase-id").withName("PHASE").withNamespace("namespace").withMunicipalityId("municipalityId");
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(java.util.Optional.of(phaseEntity));
		when(phaseRepositoryMock.save(any())).thenReturn(phaseEntity);

		final var patch = new se.sundsvall.supportmanagement.api.model.metadata.Phase();
		patch.setDisplayName("Updated");
		final var result = metadataService.patchPhase("phase-id", "namespace", "municipalityId", patch);

		assertThat(result).isNotNull();
		verify(phaseRepositoryMock).save(any());
	}

	@Test
	void patchPhaseNotFound() {
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(java.util.Optional.empty());

		assertThrows(ThrowableProblem.class, () -> metadataService.patchPhase("phaseId", "namespace", "municipalityId", new se.sundsvall.supportmanagement.api.model.metadata.Phase()));
	}

	@Test
	void deletePhaseNotFound() {
		when(phaseRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(false);

		assertThrows(ThrowableProblem.class, () -> metadataService.deletePhase("phaseId", "namespace", "municipalityId"));
	}

	@Test
	void deletePhase() {
		when(phaseRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(true);
		when(errandsRepositoryMock.existsByPhasesPhaseEntityId(any())).thenReturn(false);

		metadataService.deletePhase("phaseId", "namespace", "municipalityId");

		verify(errandsRepositoryMock).existsByPhasesPhaseEntityId("phaseId");
		verify(phaseRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId("phaseId", "namespace", "municipalityId");
	}

	@Test
	void deletePhaseReferencedByErrand() {
		when(phaseRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(true);
		when(errandsRepositoryMock.existsByPhasesPhaseEntityId(any())).thenReturn(true);

		assertThrows(ThrowableProblem.class, () -> metadataService.deletePhase("phaseId", "namespace", "municipalityId"));

		verify(errandsRepositoryMock).existsByPhasesPhaseEntityId("phaseId");
		verify(phaseRepositoryMock, never()).deleteByIdAndNamespaceAndMunicipalityId(any(), any(), any());
	}

	// =================================================================
	// Phase Transition tests
	// =================================================================

	@Test
	void createPhaseTransition() {
		final var phaseEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create()
			.withId("phase-id").withName("PHASE").withNamespace("namespace").withMunicipalityId("municipalityId");
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId("phase-id", "namespace", "municipalityId")).thenReturn(java.util.Optional.of(phaseEntity));
		when(phaseRepositoryMock.existsByIdAndNamespaceAndMunicipalityId("target-id", "namespace", "municipalityId")).thenReturn(true);
		when(phaseRepositoryMock.save(any())).thenReturn(phaseEntity);

		final var transition = new se.sundsvall.supportmanagement.api.model.metadata.PhaseTransition();
		transition.setTargetPhaseId("target-id");

		metadataService.createPhaseTransition("namespace", "municipalityId", "phase-id", transition);

		verify(phaseRepositoryMock).save(any());
	}

	@Test
	void createPhaseTransitionPhaseNotFound() {
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(java.util.Optional.empty());

		assertThrows(ThrowableProblem.class, () -> metadataService.createPhaseTransition("namespace", "municipalityId", "phaseId", new se.sundsvall.supportmanagement.api.model.metadata.PhaseTransition()));
	}

	@Test
	void createPhaseTransitionTargetNotFound() {
		final var phaseEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create().withId("phase-id");
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId("phase-id", "namespace", "municipalityId")).thenReturn(java.util.Optional.of(phaseEntity));
		when(phaseRepositoryMock.existsByIdAndNamespaceAndMunicipalityId("bad-target", "namespace", "municipalityId")).thenReturn(false);

		final var transition = new se.sundsvall.supportmanagement.api.model.metadata.PhaseTransition();
		transition.setTargetPhaseId("bad-target");

		assertThrows(ThrowableProblem.class, () -> metadataService.createPhaseTransition("namespace", "municipalityId", "phase-id", transition));
	}

	@Test
	void findPhaseTransitions() {
		final var phaseEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create()
			.withId("phase-id").withName("PHASE");
		final var transitionEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseTransitionEntity.create()
			.withId("t-id").withTargetPhaseId("target-id").withPhaseEntity(phaseEntity);
		phaseEntity.setTransitions(new java.util.ArrayList<>(List.of(transitionEntity)));
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId("phase-id", "namespace", "municipalityId")).thenReturn(java.util.Optional.of(phaseEntity));

		final var result = metadataService.findPhaseTransitions("namespace", "municipalityId", "phase-id");

		assertThat(result).hasSize(1);
		assertThat(result.getFirst().getId()).isEqualTo("t-id");
	}

	@Test
	void findPhaseTransitionsPhaseNotFound() {
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(java.util.Optional.empty());

		assertThrows(ThrowableProblem.class, () -> metadataService.findPhaseTransitions("namespace", "municipalityId", "phaseId"));
	}

	@Test
	void deletePhaseTransition() {
		final var phaseEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create().withId("phase-id");
		final var transitionEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseTransitionEntity.create()
			.withId("t-id").withTargetPhaseId("target-id").withPhaseEntity(phaseEntity);
		phaseEntity.setTransitions(new java.util.ArrayList<>(List.of(transitionEntity)));
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId("phase-id", "namespace", "municipalityId")).thenReturn(java.util.Optional.of(phaseEntity));
		when(phaseRepositoryMock.save(any())).thenReturn(phaseEntity);

		metadataService.deletePhaseTransition("namespace", "municipalityId", "phase-id", "t-id");

		verify(phaseRepositoryMock).save(any());
	}

	@Test
	void deletePhaseTransitionNotFound() {
		final var phaseEntity = se.sundsvall.supportmanagement.integration.db.model.PhaseEntity.create().withId("phase-id");
		phaseEntity.setTransitions(new java.util.ArrayList<>());
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId("phase-id", "namespace", "municipalityId")).thenReturn(java.util.Optional.of(phaseEntity));

		assertThrows(ThrowableProblem.class, () -> metadataService.deletePhaseTransition("namespace", "municipalityId", "phase-id", "nonexistent"));
	}

	@Test
	void deletePhaseTransitionPhaseNotFound() {
		when(phaseRepositoryMock.findByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(java.util.Optional.empty());

		assertThrows(ThrowableProblem.class, () -> metadataService.deletePhaseTransition("namespace", "municipalityId", "phaseId", "transitionId"));
	}

	// =================================================================
	// MeasureType tests
	// =================================================================

	@Test
	void createMeasureType() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "INTERVENTION";
		final var id = "generated-id";

		// Mock
		when(measureTypeRepositoryMock.save(any())).thenReturn(MeasureTypeEntity.create().withId(id).withName(name).withMeasureGroups(Set.of("MANAGERS")));

		// Call
		final var result = metadataService.createMeasureType(namespace, municipalityId, MeasureType.create().withName(name).withMeasureGroups(List.of("MANAGERS")));

		// Verifications
		assertThat(result).isEqualTo(id);
		verify(measureTypeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(measureTypeRepositoryMock).save(any());
	}

	@Test
	void createMeasureTypeDuplicate() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "INTERVENTION";

		// Mock
		when(measureTypeRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var measureType = MeasureType.create().withName(name).withMeasureGroups(List.of("MANAGERS"));
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.createMeasureType(namespace, municipalityId, measureType));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		verify(measureTypeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(measureTypeRepositoryMock);
	}

	@Test
	void getMeasureType() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(measureTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(measureTypeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(MeasureTypeEntity.create().withId(id).withName("name").withMeasureGroups(Set.of("group")));

		// Call
		final var result = metadataService.getMeasureType(namespace, municipalityId, id);

		// Verifications
		assertThat(result).isNotNull();
		verify(measureTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(measureTypeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(measureTypeRepositoryMock);
	}

	@Test
	void getMeasureTypeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.getMeasureType(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(measureTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(measureTypeRepositoryMock);
	}

	@Test
	void findMeasureTypes() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var measureTypeEntityList = List.of(
			MeasureTypeEntity.create().withName("TYPE-1").withMeasureGroups(Set.of("GROUP-1")),
			MeasureTypeEntity.create().withName("TYPE-2").withMeasureGroups(Set.of("GROUP-2")));

		// Mock
		when(measureTypeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(measureTypeEntityList);

		// Call
		final var result = metadataService.findMeasureTypes(namespace, municipalityId, null, Sort.unsorted());

		// Verifications
		assertThat(result).hasSize(2).extracting(MeasureType::getName).containsExactlyInAnyOrder("TYPE-1", "TYPE-2");
		verify(measureTypeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	@Test
	void createMeasureTypeRefusesATypeNamingNoGroup() {
		final var exception = assertThrows(ThrowableProblem.class,
			() -> metadataService.createMeasureType("namespace", "2281", MeasureType.create().withName("TYPE")));

		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getMessage()).contains("must belong to at least one group");
		verifyNoInteractions(measureTypeRepositoryMock);
	}

	/** A patch that leaves the groups out keeps the groups the measure type already has. */
	@Test
	void updateMeasureTypeAcceptsAPatchLeavingTheGroupsOut() {
		final var id = "dd000000-0000-0000-0000-000000000100";
		when(measureTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(true);
		when(measureTypeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(any(), any(), any()))
			.thenReturn(MeasureTypeEntity.create().withId(id).withName("TYPE").withMeasureGroups(Set.of("MANAGERS")));
		when(measureTypeRepositoryMock.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

		final var result = metadataService.updateMeasureType("namespace", "2281", id, MeasureType.create().withDisplayName("Renamed"));

		assertThat(result.getMeasureGroups()).containsExactly("MANAGERS");
	}

	@Test
	void updateMeasureTypeRefusesEmptiedGroups() {
		final var exception = assertThrows(ThrowableProblem.class,
			() -> metadataService.updateMeasureType("namespace", "2281", "dd000000-0000-0000-0000-000000000100",
				MeasureType.create().withMeasureGroups(List.of())));

		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		verifyNoInteractions(measureTypeRepositoryMock);
	}

	/**
	 * A sort on the measure groups, which are a collection, is refused with 400 and a message naming the property.
	 */
	@Test
	void findMeasureTypesRefusesASortOnTheGroups() {
		final var exception = assertThrows(ThrowableProblem.class,
			() -> metadataService.findMeasureTypes("namespace", "2281", null, Sort.by("measureGroup")));

		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getMessage()).contains("'measureGroup' is not a property a measure type can be sorted by");
		verifyNoInteractions(measureTypeRepositoryMock);
	}

	@Test
	void findMeasureTypesAllowsASortOnAScalar() {
		when(measureTypeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(List.of());

		assertThat(metadataService.findMeasureTypes("namespace", "2281", null, Sort.by("displayName"))).isEmpty();
	}

	@Test
	void findMeasureTypesByGroup() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var measureGroup = "GROUP-1";
		final var measureTypeEntityList = List.of(
			MeasureTypeEntity.create().withName("TYPE-1").withMeasureGroups(Set.of(measureGroup)));

		// Mock
		when(measureTypeRepositoryMock.findAllByNamespaceAndMunicipalityIdAndMeasureGroupsContaining(any(), any(), any(), any(Sort.class))).thenReturn(measureTypeEntityList);

		// Call
		final var result = metadataService.findMeasureTypes(namespace, municipalityId, measureGroup, Sort.unsorted());

		// Verifications
		assertThat(result).hasSize(1).extracting(MeasureType::getName).containsExactly("TYPE-1");
		verify(measureTypeRepositoryMock).findAllByNamespaceAndMunicipalityIdAndMeasureGroupsContaining(namespace, municipalityId, measureGroup, Sort.by(DEFAULT_SORT));
	}

	@Test
	void deleteMeasureType() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(measureTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(any(), any(), any())).thenReturn(true);

		// Call
		metadataService.deleteMeasureType(namespace, municipalityId, id);

		// Verifications
		verify(measureTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(measureTypeRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
	}

	@Test
	void deleteMeasureTypeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.deleteMeasureType(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(measureTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(measureTypeRepositoryMock);
	}

	@Test
	void updateMeasureType() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = MeasureTypeEntity.create().withId(id).withName("name").withMeasureGroups(Set.of("group"));
		final var measureType = MeasureType.create().withName("newName").withMeasureGroups(List.of("newGroup"));

		// Mock
		when(measureTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(measureTypeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(measureTypeRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateMeasureType(namespace, municipalityId, id, measureType);

		// Verifications
		assertThat(result).isNotNull();
		verify(measureTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(measureTypeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(measureTypeRepositoryMock).save(entity);
		verifyNoMoreInteractions(measureTypeRepositoryMock);
	}

	@Test
	void updateMeasureTypeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(measureTypeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(false);

		// Call
		final var measureType = MeasureType.create().withName("name").withMeasureGroups(List.of("group"));
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateMeasureType(namespace, municipalityId, id, measureType));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(measureTypeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(measureTypeRepositoryMock);
	}

	// =================================================================
	// AttachmentPurpose tests
	// =================================================================

	@Test
	void createAttachmentPurpose() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "RESPONSE";
		final var id = "generated-id";

		// Mock
		when(attachmentPurposeRepositoryMock.save(any())).thenReturn(AttachmentPurposeEntity.create().withId(id).withName(name));

		// Call
		final var result = metadataService.createAttachmentPurpose(namespace, municipalityId, AttachmentPurpose.create().withName(name).withDisplayName("Inkommen handling"));

		// Verifications
		assertThat(result).isEqualTo(id);
		verify(attachmentPurposeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(attachmentPurposeRepositoryMock).save(any());
	}

	@Test
	void createAttachmentPurposeDuplicate() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "RESPONSE";

		// Mock
		when(attachmentPurposeRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var attachmentPurpose = AttachmentPurpose.create().withName(name);
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.createAttachmentPurpose(namespace, municipalityId, attachmentPurpose));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		verify(attachmentPurposeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(attachmentPurposeRepositoryMock);
	}

	@Test
	void getAttachmentPurpose() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(attachmentPurposeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(attachmentPurposeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(AttachmentPurposeEntity.create().withId(id).withName("RESPONSE"));

		// Call
		final var result = metadataService.getAttachmentPurpose(namespace, municipalityId, id);

		// Verifications
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getName()).isEqualTo("RESPONSE");
		verify(attachmentPurposeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(attachmentPurposeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(attachmentPurposeRepositoryMock);
	}

	@Test
	void getAttachmentPurposeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.getAttachmentPurpose(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(attachmentPurposeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(attachmentPurposeRepositoryMock);
	}

	@Test
	void findAttachmentPurposes() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var entities = List.of(
			AttachmentPurposeEntity.create().withName("SUPPORTING"),
			AttachmentPurposeEntity.create().withName("RESPONSE"));

		// Mock
		when(attachmentPurposeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(entities);

		// Call
		final var result = metadataService.findAttachmentPurposes(namespace, municipalityId, Sort.unsorted());

		// Verifications
		assertThat(result).extracting(AttachmentPurpose::getName).containsExactly("SUPPORTING", "RESPONSE");
		verify(attachmentPurposeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	@Test
	void deleteAttachmentPurpose() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(attachmentPurposeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);

		// Call
		metadataService.deleteAttachmentPurpose(namespace, municipalityId, id);

		// Verifications
		verify(attachmentRepositoryMock).existsByPurposeId(id);
		verify(attachmentPurposeRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
	}

	@Test
	void deleteAttachmentPurposeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.deleteAttachmentPurpose(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(attachmentPurposeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(attachmentPurposeRepositoryMock);
		verifyNoInteractions(attachmentRepositoryMock);
	}

	/**
	 * A purpose still given to an attachment is not deleted; it has to be cleared from the attachments first.
	 */
	@Test
	void deleteAttachmentPurposeInUse() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(attachmentPurposeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(attachmentRepositoryMock.existsByPurposeId(id)).thenReturn(true);

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.deleteAttachmentPurpose(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("AttachmentPurpose 'id' cannot be deleted because it is referenced by one or more attachments");
		verify(attachmentPurposeRepositoryMock, never()).deleteByIdAndNamespaceAndMunicipalityId(any(), any(), any());
	}

	@Test
	void updateAttachmentPurpose() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = AttachmentPurposeEntity.create().withId(id).withName("RESPONSE").withDisplayName("Svar");

		// Mock
		when(attachmentPurposeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(attachmentPurposeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(attachmentPurposeRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateAttachmentPurpose(namespace, municipalityId, id, AttachmentPurpose.create().withDisplayName("Inkommen handling"));

		// Verifications
		assertThat(result.getDisplayName()).isEqualTo("Inkommen handling");
		verify(attachmentPurposeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(attachmentPurposeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(attachmentPurposeRepositoryMock).save(entity);
		verifyNoMoreInteractions(attachmentPurposeRepositoryMock);
	}

	@Test
	void updateAttachmentPurposeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var attachmentPurpose = AttachmentPurpose.create().withDisplayName("Inkommen handling");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateAttachmentPurpose(namespace, municipalityId, id, attachmentPurpose));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(attachmentPurposeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(attachmentPurposeRepositoryMock);
	}

	@Test
	void updateAttachmentPurposeRenamed() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = AttachmentPurposeEntity.create().withId(id).withName("RESPONSE");

		// Mock
		when(attachmentPurposeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(attachmentPurposeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(attachmentPurposeRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateAttachmentPurpose(namespace, municipalityId, id, AttachmentPurpose.create().withName("REPLY"));

		// Verifications
		assertThat(result.getName()).isEqualTo("REPLY");
		verify(attachmentPurposeRepositoryMock).existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "REPLY", id);
		verify(attachmentPurposeRepositoryMock).save(entity);
	}

	/** A name another purpose of the namespace already has is refused. */
	@Test
	void updateAttachmentPurposeToANameAnotherPurposeHas() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(attachmentPurposeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(attachmentPurposeRepositoryMock.existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "RESPONSE", id)).thenReturn(true);

		// Call
		final var attachmentPurpose = AttachmentPurpose.create().withName("RESPONSE");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateAttachmentPurpose(namespace, municipalityId, id, attachmentPurpose));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("AttachmentPurpose 'RESPONSE' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(attachmentPurposeRepositoryMock, never()).save(any());
	}

	// =================================================================
	// DecisionOutcome tests
	// =================================================================

	@Test
	void createDecisionOutcome() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "APPROVAL";
		final var id = "generated-id";

		// Mock
		when(decisionOutcomeRepositoryMock.save(any())).thenReturn(DecisionOutcomeEntity.create().withId(id).withName(name));

		// Call
		final var result = metadataService.createDecisionOutcome(namespace, municipalityId, DecisionOutcome.create().withName(name).withDisplayName("Bifall"));

		// Verifications
		assertThat(result).isEqualTo(id);
		verify(decisionOutcomeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(decisionOutcomeRepositoryMock).save(any());
	}

	@Test
	void createDecisionOutcomeDuplicate() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "APPROVAL";

		// Mock
		when(decisionOutcomeRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var decisionOutcome = DecisionOutcome.create().withName(name);
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.createDecisionOutcome(namespace, municipalityId, decisionOutcome));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("DecisionOutcome 'APPROVAL' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(decisionOutcomeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(decisionOutcomeRepositoryMock);
	}

	@Test
	void getDecisionOutcome() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(decisionOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(decisionOutcomeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(DecisionOutcomeEntity.create().withId(id).withName("APPROVAL"));

		// Call
		final var result = metadataService.getDecisionOutcome(namespace, municipalityId, id);

		// Verifications
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getName()).isEqualTo("APPROVAL");
		verify(decisionOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(decisionOutcomeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(decisionOutcomeRepositoryMock);
	}

	@Test
	void getDecisionOutcomeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.getDecisionOutcome(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(decisionOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(decisionOutcomeRepositoryMock);
	}

	@Test
	void findDecisionOutcomes() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var entities = List.of(
			DecisionOutcomeEntity.create().withName("APPROVAL"),
			DecisionOutcomeEntity.create().withName("REJECTION"));

		// Mock
		when(decisionOutcomeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(entities);

		// Call
		final var result = metadataService.findDecisionOutcomes(namespace, municipalityId, Sort.unsorted());

		// Verifications
		assertThat(result).extracting(DecisionOutcome::getName).containsExactly("APPROVAL", "REJECTION");
		verify(decisionOutcomeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	@Test
	void deleteDecisionOutcome() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(decisionOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);

		// Call
		metadataService.deleteDecisionOutcome(namespace, municipalityId, id);

		// Verifications
		verify(decisionOutcomeRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
	}

	@Test
	void deleteDecisionOutcomeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.deleteDecisionOutcome(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(decisionOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(decisionOutcomeRepositoryMock);
	}

	@Test
	void updateDecisionOutcome() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = DecisionOutcomeEntity.create().withId(id).withName("APPROVAL").withDisplayName("Bifall");

		// Mock
		when(decisionOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(decisionOutcomeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(decisionOutcomeRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateDecisionOutcome(namespace, municipalityId, id, DecisionOutcome.create().withDisplayName("Bifall i sin helhet"));

		// Verifications
		assertThat(result.getDisplayName()).isEqualTo("Bifall i sin helhet");
		verify(decisionOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(decisionOutcomeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(decisionOutcomeRepositoryMock).save(entity);
		verifyNoMoreInteractions(decisionOutcomeRepositoryMock);
	}

	@Test
	void updateDecisionOutcomeRenamed() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = DecisionOutcomeEntity.create().withId(id).withName("APPROVAL");

		// Mock
		when(decisionOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(decisionOutcomeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(decisionOutcomeRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateDecisionOutcome(namespace, municipalityId, id, DecisionOutcome.create().withName("GRANTED"));

		// Verifications
		assertThat(result.getName()).isEqualTo("GRANTED");
		verify(decisionOutcomeRepositoryMock).existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "GRANTED", id);
		verify(decisionOutcomeRepositoryMock).save(entity);
	}

	/** A name another outcome of the namespace already has is refused. */
	@Test
	void updateDecisionOutcomeToANameAnotherOutcomeHas() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(decisionOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(decisionOutcomeRepositoryMock.existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "APPROVAL", id)).thenReturn(true);

		// Call
		final var decisionOutcome = DecisionOutcome.create().withName("APPROVAL");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateDecisionOutcome(namespace, municipalityId, id, decisionOutcome));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("DecisionOutcome 'APPROVAL' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(decisionOutcomeRepositoryMock, never()).save(any());
	}

	@Test
	void updateDecisionOutcomeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var decisionOutcome = DecisionOutcome.create().withDisplayName("Bifall");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateDecisionOutcome(namespace, municipalityId, id, decisionOutcome));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(decisionOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(decisionOutcomeRepositoryMock);
	}

	// =================================================================
	// ResolutionCode tests
	// =================================================================

	@Test
	void createResolutionCode() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var name = "SOLVED";
		when(resolutionCodeRepositoryMock.save(any())).thenReturn(ResolutionCodeEntity.create().withId(id).withName(name));

		// Act
		final var result = metadataService.createResolutionCode(namespace, municipalityId, ResolutionCode.create().withName(name).withDisplayName("Löst"));

		// Assert
		assertThat(result).isEqualTo(id);
		verify(resolutionCodeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(resolutionCodeRepositoryMock).save(ResolutionCodeEntity.create().withNamespace(namespace).withMunicipalityId(municipalityId).withName(name).withDisplayName("Löst"));
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	@Test
	void createResolutionCodeDuplicate() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "SOLVED";
		when(resolutionCodeRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Act
		final var resolutionCode = ResolutionCode.create().withName(name);
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.createResolutionCode(namespace, municipalityId, resolutionCode));

		// Assert
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("ResolutionCode 'SOLVED' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(resolutionCodeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	@Test
	void getResolutionCode() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		when(resolutionCodeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(resolutionCodeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(ResolutionCodeEntity.create().withId(id).withName("SOLVED"));

		// Act
		final var result = metadataService.getResolutionCode(namespace, municipalityId, id);

		// Assert
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getName()).isEqualTo("SOLVED");
		verify(resolutionCodeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(resolutionCodeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	@Test
	void getResolutionCodeNotFound() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Act
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.getResolutionCode(namespace, municipalityId, id));

		// Assert
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(exception.getDetail()).isEqualTo("ResolutionCode 'id' is not present in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(resolutionCodeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	@Test
	void findResolutionCodes() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var entities = List.of(
			ResolutionCodeEntity.create().withName("SOLVED"),
			ResolutionCodeEntity.create().withName("HANDED_OVER"));
		when(resolutionCodeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(entities);

		// Act
		final var result = metadataService.findResolutionCodes(namespace, municipalityId, Sort.unsorted());

		// Assert
		assertThat(result).extracting(ResolutionCode::getName).containsExactly("SOLVED", "HANDED_OVER");
		verify(resolutionCodeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	@Test
	void findResolutionCodesWithSort() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var sort = Sort.by("name");

		// Act
		final var result = metadataService.findResolutionCodes(namespace, municipalityId, sort);

		// Assert
		assertThat(result).isEmpty();
		verify(resolutionCodeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, sort);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	@Test
	void deleteResolutionCode() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		when(resolutionCodeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(resolutionCodeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(ResolutionCodeEntity.create().withId(id).withName("SOLVED"));

		// Act
		metadataService.deleteResolutionCode(namespace, municipalityId, id);

		// Assert
		verify(resolutionCodeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(resolutionCodeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(errandsRepositoryMock).existsByNamespaceAndMunicipalityIdAndResolution(namespace, municipalityId, "SOLVED");
		verify(resolutionCodeRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock, errandsRepositoryMock);
	}

	@Test
	void deleteResolutionCodeInUse() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		when(resolutionCodeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(resolutionCodeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(ResolutionCodeEntity.create().withId(id).withName("SOLVED"));
		when(errandsRepositoryMock.existsByNamespaceAndMunicipalityIdAndResolution(namespace, municipalityId, "SOLVED")).thenReturn(true);

		// Act
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.deleteResolutionCode(namespace, municipalityId, id));

		// Assert
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("ResolutionCode 'SOLVED' is used by one or more errands and can only be deprecated");
		verify(resolutionCodeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(resolutionCodeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(errandsRepositoryMock).existsByNamespaceAndMunicipalityIdAndResolution(namespace, municipalityId, "SOLVED");
		verify(resolutionCodeRepositoryMock, never()).deleteByIdAndNamespaceAndMunicipalityId(any(), any(), any());
		verifyNoMoreInteractions(resolutionCodeRepositoryMock, errandsRepositoryMock);
	}

	@Test
	void deleteResolutionCodeNotFound() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Act
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.deleteResolutionCode(namespace, municipalityId, id));

		// Assert
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(resolutionCodeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
		verifyNoInteractions(errandsRepositoryMock);
	}

	@Test
	void updateResolutionCode() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = ResolutionCodeEntity.create().withId(id).withName("SOLVED").withDisplayName("Löst");
		when(resolutionCodeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(resolutionCodeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(resolutionCodeRepositoryMock.save(entity)).thenReturn(entity);

		// Act
		final var result = metadataService.updateResolutionCode(namespace, municipalityId, id, ResolutionCode.create().withName("SOLVED").withDisplayName("Löst helt").withDeprecated(true));

		// Assert
		assertThat(result.getName()).isEqualTo("SOLVED");
		assertThat(result.getDisplayName()).isEqualTo("Löst helt");
		assertThat(result.getDeprecated()).isTrue();
		verify(resolutionCodeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(resolutionCodeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(resolutionCodeRepositoryMock).save(entity);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	@Test
	void updateResolutionCodeWithChangedName() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		when(resolutionCodeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(resolutionCodeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(ResolutionCodeEntity.create().withId(id).withName("SOLVED"));

		// Act
		final var resolutionCode = ResolutionCode.create().withName("FIXED");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateResolutionCode(namespace, municipalityId, id, resolutionCode));

		// Assert
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("The name of ResolutionCode 'SOLVED' cannot be changed");
		verify(resolutionCodeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(resolutionCodeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	@Test
	void updateResolutionCodeNotFound() {

		// Arrange
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Act
		final var resolutionCode = ResolutionCode.create().withDisplayName("Löst");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateResolutionCode(namespace, municipalityId, id, resolutionCode));

		// Assert
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(resolutionCodeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(resolutionCodeRepositoryMock);
	}

	// =================================================================
	// StatementOutcome tests
	// =================================================================

	@Test
	void createStatementOutcome() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "NO_RESPONSE";
		final var id = "generated-id";

		// Mock
		when(statementOutcomeRepositoryMock.save(any())).thenReturn(StatementOutcomeEntity.create().withId(id).withName(name));

		// Call
		final var result = metadataService.createStatementOutcome(namespace, municipalityId, StatementOutcome.create().withName(name).withResponded(false));

		// Verifications
		assertThat(result).isEqualTo(id);
		verify(statementOutcomeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(statementOutcomeRepositoryMock).save(any());
	}

	@Test
	void createStatementOutcomeDuplicate() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "SUPPORTS";

		// Mock
		when(statementOutcomeRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var statementOutcome = StatementOutcome.create().withName(name);
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.createStatementOutcome(namespace, municipalityId, statementOutcome));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("StatementOutcome 'SUPPORTS' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(statementOutcomeRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(statementOutcomeRepositoryMock);
	}

	@Test
	void getStatementOutcome() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(statementOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(statementOutcomeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(StatementOutcomeEntity.create().withId(id).withName("NO_RESPONSE"));

		// Call
		final var result = metadataService.getStatementOutcome(namespace, municipalityId, id);

		// Verifications
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getName()).isEqualTo("NO_RESPONSE");
		assertThat(result.getResponded()).isFalse();
		verify(statementOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(statementOutcomeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(statementOutcomeRepositoryMock);
	}

	@Test
	void getStatementOutcomeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.getStatementOutcome(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(statementOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(statementOutcomeRepositoryMock);
	}

	@Test
	void findStatementOutcomes() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var entities = List.of(
			StatementOutcomeEntity.create().withName("SUPPORTS"),
			StatementOutcomeEntity.create().withName("NO_RESPONSE"));

		// Mock
		when(statementOutcomeRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(entities);

		// Call
		final var result = metadataService.findStatementOutcomes(namespace, municipalityId, Sort.unsorted());

		// Verifications
		assertThat(result).extracting(StatementOutcome::getName).containsExactly("SUPPORTS", "NO_RESPONSE");
		verify(statementOutcomeRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
	}

	@Test
	void deleteStatementOutcome() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(statementOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);

		// Call
		metadataService.deleteStatementOutcome(namespace, municipalityId, id);

		// Verifications
		verify(statementOutcomeRepositoryMock).deleteByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
	}

	@Test
	void deleteStatementOutcomeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.deleteStatementOutcome(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(statementOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(statementOutcomeRepositoryMock);
	}

	@Test
	void updateStatementOutcome() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = StatementOutcomeEntity.create().withId(id).withName("NO_RESPONSE").withResponded(true);

		// Mock
		when(statementOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(statementOutcomeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(statementOutcomeRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateStatementOutcome(namespace, municipalityId, id, StatementOutcome.create().withResponded(false));

		// Verifications
		assertThat(result.getResponded()).isFalse();
		verify(statementOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(statementOutcomeRepositoryMock).getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(statementOutcomeRepositoryMock).save(entity);
		verifyNoMoreInteractions(statementOutcomeRepositoryMock);
	}

	@Test
	void updateStatementOutcomeRenamed() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = StatementOutcomeEntity.create().withId(id).withName("SUPPORTS").withResponded(true);

		// Mock
		when(statementOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(statementOutcomeRepositoryMock.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(entity);
		when(statementOutcomeRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateStatementOutcome(namespace, municipalityId, id, StatementOutcome.create().withName("APPROVES"));

		// Verifications
		assertThat(result.getName()).isEqualTo("APPROVES");
		assertThat(result.getResponded()).isTrue();
		verify(statementOutcomeRepositoryMock).existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "APPROVES", id);
		verify(statementOutcomeRepositoryMock).save(entity);
	}

	/** A name another outcome of the namespace already has is refused. */
	@Test
	void updateStatementOutcomeToANameAnotherOutcomeHas() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(statementOutcomeRepositoryMock.existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(true);
		when(statementOutcomeRepositoryMock.existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "SUPPORTS", id)).thenReturn(true);

		// Call
		final var statementOutcome = StatementOutcome.create().withName("SUPPORTS");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateStatementOutcome(namespace, municipalityId, id, statementOutcome));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("StatementOutcome 'SUPPORTS' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(statementOutcomeRepositoryMock, never()).save(any());
	}

	@Test
	void updateStatementOutcomeNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var statementOutcome = StatementOutcome.create().withDisplayName("Tillstyrker");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateStatementOutcome(namespace, municipalityId, id, statementOutcome));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(statementOutcomeRepositoryMock).existsByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(statementOutcomeRepositoryMock);
	}

	// =================================================================
	// NoteCategory tests
	// =================================================================

	@Test
	void createNoteCategory() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "PHONE_CALL";
		final var id = "generated-id";

		// Mock
		when(noteCategoryRepositoryMock.save(any())).thenReturn(NoteCategoryEntity.create().withId(id).withName(name));

		// Call
		final var result = metadataService.createNoteCategory(namespace, municipalityId, NoteCategory.create().withName(name).withDisplayName("Telefonsamtal").withSortOrder(1));

		// Verifications
		assertThat(result).isEqualTo(id);
		verify(noteCategoryRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verify(noteCategoryRepositoryMock).save(NoteCategoryEntity.create()
			.withNamespace(namespace)
			.withMunicipalityId(municipalityId)
			.withName(name)
			.withDisplayName("Telefonsamtal")
			.withSortOrder(1));
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void createNoteCategoryDuplicate() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var name = "PHONE_CALL";

		// Mock
		when(noteCategoryRepositoryMock.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name)).thenReturn(true);

		// Call
		final var noteCategory = NoteCategory.create().withName(name);
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.createNoteCategory(namespace, municipalityId, noteCategory));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("NoteCategory 'PHONE_CALL' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(noteCategoryRepositoryMock).existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, name);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void getNoteCategory() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(noteCategoryRepositoryMock.findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(Optional.of(NoteCategoryEntity.create().withId(id).withName("PHONE_CALL").withDeprecated(true)));

		// Call
		final var result = metadataService.getNoteCategory(namespace, municipalityId, id);

		// Verifications
		assertThat(result).isEqualTo(NoteCategory.create().withId(id).withName("PHONE_CALL").withDeprecated(true));
		verify(noteCategoryRepositoryMock).findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void getNoteCategoryNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.getNoteCategory(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(exception.getDetail()).isEqualTo("NoteCategory 'id' is not present in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(noteCategoryRepositoryMock).findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void findNoteCategories() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var entities = List.of(
			NoteCategoryEntity.create().withName("PHONE_CALL"),
			NoteCategoryEntity.create().withName("GENERAL"));

		// Mock
		when(noteCategoryRepositoryMock.findAllByNamespaceAndMunicipalityId(any(), any(), any(Sort.class))).thenReturn(entities);

		// Call
		final var result = metadataService.findNoteCategories(namespace, municipalityId, Sort.unsorted());

		// Verifications
		assertThat(result).extracting(NoteCategory::getName).containsExactly("PHONE_CALL", "GENERAL");
		verify(noteCategoryRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.by(DEFAULT_SORT));
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void findNoteCategoriesWithSort() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var sort = Sort.by(Sort.Direction.DESC, "name");

		// Call
		final var result = metadataService.findNoteCategories(namespace, municipalityId, sort);

		// Verifications
		assertThat(result).isEmpty();
		verify(noteCategoryRepositoryMock).findAllByNamespaceAndMunicipalityId(namespace, municipalityId, sort);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void deleteNoteCategory() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = NoteCategoryEntity.create().withId(id).withName("PHONE_CALL");

		// Mock
		when(noteCategoryRepositoryMock.findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(Optional.of(entity));

		// Call
		metadataService.deleteNoteCategory(namespace, municipalityId, id);

		// Verifications
		verify(noteCategoryRepositoryMock).findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(noteCategoryRepositoryMock).delete(entity);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void deleteNoteCategoryNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.deleteNoteCategory(namespace, municipalityId, id));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(noteCategoryRepositoryMock).findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	/**
	 * A patch without a name leaves the name as it is, so no other category is looked up by it.
	 */
	@Test
	void updateNoteCategory() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = NoteCategoryEntity.create().withId(id).withName("PHONE_CALL");

		// Mock
		when(noteCategoryRepositoryMock.findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(Optional.of(entity));
		when(noteCategoryRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateNoteCategory(namespace, municipalityId, id, NoteCategory.create().withDeprecated(true));

		// Verifications
		assertThat(result).isEqualTo(NoteCategory.create().withId(id).withName("PHONE_CALL").withDeprecated(true));
		verify(noteCategoryRepositoryMock).findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(noteCategoryRepositoryMock).save(entity);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void updateNoteCategoryRenamed() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";
		final var entity = NoteCategoryEntity.create().withId(id).withName("PHONE_CALL");

		// Mock
		when(noteCategoryRepositoryMock.findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(Optional.of(entity));
		when(noteCategoryRepositoryMock.save(entity)).thenReturn(entity);

		// Call
		final var result = metadataService.updateNoteCategory(namespace, municipalityId, id, NoteCategory.create().withName("PHONE"));

		// Verifications
		assertThat(result.getName()).isEqualTo("PHONE");
		verify(noteCategoryRepositoryMock).findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(noteCategoryRepositoryMock).existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "PHONE", id);
		verify(noteCategoryRepositoryMock).save(entity);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	/**
	 * A name another category of the namespace already has is refused.
	 */
	@Test
	void updateNoteCategoryToANameAnotherCategoryHas() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Mock
		when(noteCategoryRepositoryMock.findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).thenReturn(Optional.of(NoteCategoryEntity.create().withId(id).withName("PHONE_CALL")));
		when(noteCategoryRepositoryMock.existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "GENERAL", id)).thenReturn(true);

		// Call
		final var noteCategory = NoteCategory.create().withName("GENERAL");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateNoteCategory(namespace, municipalityId, id, noteCategory));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("NoteCategory 'GENERAL' already exists in namespace 'namespace' for municipalityId 'municipalityId'");
		verify(noteCategoryRepositoryMock).findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verify(noteCategoryRepositoryMock).existsByNamespaceAndMunicipalityIdAndNameAndIdNot(namespace, municipalityId, "GENERAL", id);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}

	@Test
	void updateNoteCategoryNotFound() {
		// Setup
		final var namespace = "namespace";
		final var municipalityId = "municipalityId";
		final var id = "id";

		// Call
		final var noteCategory = NoteCategory.create().withName("GENERAL");
		final var exception = assertThrows(ThrowableProblem.class, () -> metadataService.updateNoteCategory(namespace, municipalityId, id, noteCategory));

		// Verifications
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verify(noteCategoryRepositoryMock).findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);
		verifyNoMoreInteractions(noteCategoryRepositoryMock);
	}
}
