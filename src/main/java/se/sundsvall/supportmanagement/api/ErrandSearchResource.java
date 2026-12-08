package se.sundsvall.supportmanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import se.sundsvall.dept44.common.validators.annotation.ValidMunicipalityId;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.supportmanagement.api.model.errand.Errand;
import se.sundsvall.supportmanagement.api.model.errand.SearchCountResponse;
import se.sundsvall.supportmanagement.api.model.job.JobResponse;
import se.sundsvall.supportmanagement.model.ErrandIndex;
import se.sundsvall.supportmanagement.service.search.ErrandSearchService;
import se.sundsvall.supportmanagement.service.search.index.ErrandReindexService;

import static org.springframework.http.HttpHeaders.LOCATION;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.accepted;
import static org.springframework.http.ResponseEntity.ok;
import static org.springframework.web.util.UriComponentsBuilder.fromPath;
import static se.sundsvall.supportmanagement.Constants.NAMESPACE_REGEXP;
import static se.sundsvall.supportmanagement.Constants.NAMESPACE_VALIDATION_MESSAGE;

@RestController
@Validated
@RequestMapping("/{municipalityId}/{namespace}/errands/search")
@Tag(name = "Errand search", description = "Full text search of errands")
class ErrandSearchResource {

	private static final String ERRAND_FIELDS = "`" + ErrandIndex.ERRAND_NUMBER + "`, `" + ErrandIndex.TITLE + "`, `" + ErrandIndex.DESCRIPTION + "`, `" + ErrandIndex.CONTACT_REASON_DESCRIPTION
		+ "`, `" + ErrandIndex.CONTACT_REASON + ".reason`, `" + ErrandIndex.STATUS + "`, `" + ErrandIndex.LIFECYCLE + "`, `" + ErrandIndex.CATEGORY + "`, `" + ErrandIndex.TYPE + "`, `" + ErrandIndex.RESOLUTION + "`, `"
		+ ErrandIndex.CHANNEL + "`, `" + ErrandIndex.PRIORITY + "`, `" + ErrandIndex.REPORTER_USER_ID + "`, `" + ErrandIndex.ASSIGNED_USER_ID + "`, `" + ErrandIndex.ASSIGNED_GROUP_ID + "`, `"
		+ ErrandIndex.ESCALATION_EMAIL + "`, `" + ErrandIndex.BUSINESS_RELATED + "`, `" + ErrandIndex.CREATED + "`, `" + ErrandIndex.MODIFIED + "`, `" + ErrandIndex.TOUCHED + "`, `"
		+ ErrandIndex.DELETED + "`, `" + ErrandIndex.DELETED_BY + "`, `" + ErrandIndex.SUSPENDED_FROM + "`, `" + ErrandIndex.SUSPENDED_TO + "`, `" + ErrandIndex.EXTERNAL_TAGS + ".key`, `" + ErrandIndex.EXTERNAL_TAG_VALUE + "`, `" + ErrandIndex.LABELS + "."
		+ ErrandIndex.METADATA_LABEL_ID + "`, `" + ErrandIndex.ATTACHMENTS + ".fileName`, `" + ErrandIndex.ATTACHMENTS + ".mimeType`.";

	/**
	 * What a query may be, at most. Long enough for anything a client composes, short enough that a query costs what a
	 * query costs: what is read out of it is read with regular expressions, over a string the client decides the length
	 * of.
	 */
	static final int QUERY_MAX_LENGTH = 2000;
	static final String QUERY_TOO_LONG = "query may be at most " + QUERY_MAX_LENGTH + " characters";

	static final String QUERY_DESCRIPTION = """
		A [Lucene query string](https://opensearch.org/docs/latest/query-dsl/full-text/query-string/), searched in an index \
		of the errands and everything attached to them. Blank matches every errand. Words are required unless the query \
		says otherwise, and matching ignores case; text fields are also stemmed for Swedish.

		| Syntax | Meaning |
		|---|---|
		| `vatten läcka` | both words, in any of the text fields |
		| `vatten OR läcka`, `vatten AND NOT läcka`, `-läcka` | boolean operators, upper case |
		| `"vatten läcka"`, `"vatten läcka"~2` | exact phrase, phrase allowing 2 words in between |
		| `status:new`, `stakeholders.lastName:berg` | a value in a specific field |
		| `title:(vatten OR gas)` | several terms against one field |
		| `jsonParameters.vehicle.regNo:abc123`, `jsonParameters.vehicle.regNo.raw:abc123` | a JSON parameter by key and path, as words or as the exact value |
		| `berg*`, `b?rg`, `*ander*` | wildcards in a value |
		| `jsonParameters.\\*.regNo:abc123`, `\\*.probability:3` | a wildcard in a field name, escaped, standing for any part of the path |
		| `bergh~1` | fuzzy, at most one edit away |
		| `created:[2025-01-01 TO 2025-12-31]`, `created:>=2025-06-01`, `created:{* TO now-7d}` | ranges, with date math. A date without a time zone is read in Swedish time (Europe/Stockholm) |
		| `_exists_:assignedUserId` | the field has a value |
		| `title:vatten^3 description:vatten` | boost a clause |

		A bare word is a search term, it is only a field name when followed by a colon. The characters \
		`+ - = && || > < ! ( ) { } [ ] ^ " ~ * ? : \\ /` are part of the syntax and are escaped with a backslash when meant literally.

		Fields of the errand: \
		""" + ERRAND_FIELDS + """

		Of its stakeholders: `stakeholders.externalId`, `stakeholders.externalIdType`, `stakeholders.role`, `stakeholders.firstName`, \
		`stakeholders.lastName`, `stakeholders.organizationName`, `stakeholders.address`, `stakeholders.careOf`, `stakeholders.zipCode`, \
		`stakeholders.city`, `stakeholders.country`, `stakeholders.contactChannels.type`, `stakeholders.contactChannels.value`, \
		`stakeholders.parameters.key`, `stakeholders.parameters.values`.
		Of its parameters: `parameters.key`, `parameters.displayName`, `parameters.parameterGroup`, `parameters.values`, \
		`jsonParameters.<key>.<path>` for every scalar in a JSON parameter (`.raw` appended for the exact value).
		Of its phases: `phases.phase.name`, `phases.phase.displayName`, `phases.started`, `phases.ended`.
		Of its measures, decisions, statements and investigations, under `measures.`, `decisions.`, `statements.` and \
		`investigations.`: `type`, `status`, `title`, `description`, `dueAt`, `completedAt`, `createdBy`, `modifiedBy`, `created`, \
		their own properties by the names of the API model, and `jsonParameters.<key>.<path>`.
		Of its communications: `communications.subject`, `communications.messageBody`, `communications.sender`, \
		`communications.direction`, `communications.type`, `communications.sent`.
		Of its notes under `/errand-notes`, not those under `/notes`: `notes.subject`, `notes.body`, `notes.role`, \
		`notes.category`, `notes.createdBy`, `notes.modifiedBy`, `notes.created`, `notes.modified`, `notes.participants.name`, \
		`notes.participants.organizationName`, `notes.participants.externalIdType`, `notes.participants.externalId`, \
		`notes.participants.role`.

		A search without a field looks in the text of all of the above.

		Where a namespace enforces access control, what the user may not read they may not search either: the fields of a \
		resource their labels do not reach (communications, decisions, statements, investigations, notes, measures, \
		parameters, JSON parameters, attachments), the fields of the errand itself their roles keep from them, and the keys of parameters and \
		JSON parameters their roles do not grant. A resource is reached whole or not at all: roles restrict the fields of the \
		errand, not the fields of what hangs off it, so a role keeping the description of an errand from a user leaves the \
		body of its communications searchable to them. Such fields are left out of a search without a field, and a query \
		naming one of them, or sorting on one, is refused with 403, as is a wildcard in a field name.

		An errand is searched by what the user may read of it, which differs with how they hold it: an errand their labels cover \
		is searched by everything their roles allow, one they cover at limited read only by what the namespace exposes for a \
		limited read, and one they reported by its reporter fields. A query naming a field of one of these and not of another is \
		answered from the errands where it may be read, without a refusal; it is refused only when no errand of the user can \
		answer it.

		A query is at most 2000 characters, and a search that has not answered within ten seconds is given up on: a \
		wildcard open at both ends, a regular expression or a fuzzy term over many fields can ask for more than the \
		index can do.""";

	static final String DRAFT_DESCRIPTION = "Drafts are left out unless the query names lifecycle, e.g. lifecycle:DRAFT. " +
		"Soft deleted errands are left out unless the query names deleted or deletedBy, e.g. _exists_:deleted.";

	static final String GROUPABLE_DESCRIPTION = "status, resolution, channel, priority, category, type, reporterUserId, assignedUserId, assignedGroupId. " +
		"Labels, parameters and JSON parameters cannot be grouped by, since an errand may carry several of each and the buckets would add up to more than the count.";

	static final String SORT_DESCRIPTION = "Without a sort the best matches come first, newest first among equals. Sortable properties: " +
		"created, modified, touched, deleted, suspendedFrom, suspendedTo, errandNumber, title, status, category, type, priority, resolution, channel, " +
		"reporterUserId, assignedUserId, assignedGroupId.";

	private final ErrandSearchService searchService;
	private final ErrandReindexService reindexService;

	ErrandSearchResource(final ErrandSearchService searchService, final ErrandReindexService reindexService) {
		this.searchService = searchService;
		this.reindexService = reindexService;
	}

	@GetMapping(produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Search errands",
		description = "Searches the errands the requesting user has access to, ranked by how well they match. " + DRAFT_DESCRIPTION + " " + SORT_DESCRIPTION
			+ " The total counts what the index answered, and the database has the last word on every hit, so a page may hold fewer errands than the total implies while an errand is indexed as something it no longer is."
			+ " A rebuild of the index puts the two back in step.",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful Operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad Request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "403", description = "The query names a resource the user may not read", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503", description = "Search not available", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "504", description = "The search took too long and was given up on", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Page<Errand>> searchErrands(
		@Parameter(name = "namespace", description = "Namespace", example = "MY_NAMESPACE") @Pattern(regexp = NAMESPACE_REGEXP, message = NAMESPACE_VALIDATION_MESSAGE) @PathVariable final String namespace,
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@Parameter(name = "query", description = QUERY_DESCRIPTION, example = "vattenläcka status:new stakeholders.lastName:berg") @Size(max = QUERY_MAX_LENGTH,
			message = QUERY_TOO_LONG) @RequestParam(required = false) final String query,
		@ParameterObject final Pageable pageable) {

		return ok(searchService.search(namespace, municipalityId, query, pageable));
	}

	@GetMapping(path = "/count", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Count matching errands",
		description = "Counts the errands a query matches, without answering with the errands themselves. The query is the one the search takes, read and refused by the same rules. " + DRAFT_DESCRIPTION
			+ " Optionally divides the count over one column of the errand with groupBy, which accepts: " + GROUPABLE_DESCRIPTION
			+ " The values of status, category, type and resolution come back in the casing the metadata of the namespace gives them, and those of priority in the casing of the enum; the identifiers and channel come back lowercased as the index holds them."
			+ " The count is the count of the search however it is divided up, so the same query may be sent to both endpoints, and the breakdown accounts for all of it:"
			+ " its buckets, withoutValue and withheld add up to the count. An errand carrying nothing in the column is counted by withoutValue, and one carrying something the user may not read by withheld, of which nothing further is said."
			+ " A column dividing the search over more values than a breakdown answers with is refused with 400 rather than answered in part."
			+ " The count is what the index answers, and unlike the search it is not held against the database afterwards, so while the index is behind it the number can be off by an errand or two. A rebuild puts the two back in step."
			+ " Sorting and paging have no meaning here and are ignored.",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful Operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad Request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "403",
				description = "The query or the column names something the user may not read",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE,
					schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503", description = "Search not available", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "504",
				description = "The count took too long and was given up on",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE,
					schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<SearchCountResponse> countErrands(
		@Parameter(name = "namespace", description = "Namespace", example = "MY_NAMESPACE") @Pattern(regexp = NAMESPACE_REGEXP, message = NAMESPACE_VALIDATION_MESSAGE) @PathVariable final String namespace,
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@Parameter(name = "query", description = QUERY_DESCRIPTION, example = "vattenläcka status:new stakeholders.lastName:berg") @Size(max = QUERY_MAX_LENGTH,
			message = QUERY_TOO_LONG) @RequestParam(required = false) final String query,
		@Parameter(name = "groupBy", description = "A column to divide the count over", example = "status") @RequestParam(required = false) final String groupBy) {

		return ok(searchService.count(namespace, municipalityId, query, groupBy));
	}

	@PostMapping(path = "/reindex", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Rebuild the search index",
		description = "Rebuilds the search index of the namespace from the database as a job and returns at once, the rebuild goes on in the background and is followed " +
			"through the job, which the Location header points at. The errands of the namespace are written anew before what they did not overwrite is removed, " +
			"so the namespace stays searchable while the rebuild is under way. Needed after an outage of the search cluster, and for errands created before " +
			"search was introduced; every namespace is rebuilt this way nightly. A changed index mapping calls for the whole index instead, across every " +
			"namespace, which POST /search/reindex drops and rebuilds. Only one rebuild runs at a time.",
		responses = {
			@ApiResponse(responseCode = "202", headers = @Header(name = LOCATION, schema = @Schema(type = "string")), description = "Rebuild started", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad Request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "403", description = "The user may not administer the namespace", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "409", description = "A rebuild is already running", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Search not available, or no thread free to carry out the rebuild",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<JobResponse> reindexErrands(
		@Parameter(name = "namespace", description = "Namespace", example = "MY_NAMESPACE") @Pattern(regexp = NAMESPACE_REGEXP, message = NAMESPACE_VALIDATION_MESSAGE) @PathVariable final String namespace,
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId) {

		final var job = reindexService.reindex(namespace, municipalityId);
		return accepted()
			.header(LOCATION, fromPath("/{municipalityId}/{namespace}/jobs/{jobId}")
				.buildAndExpand(municipalityId, namespace, job.getJobId())
				.toString())
			.body(job);
	}
}
