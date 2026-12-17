package se.sundsvall.supportmanagement.api;

import com.turkraft.springfilter.boot.Filter;
import com.turkraft.springfilter.parser.node.FilterNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import se.sundsvall.dept44.common.validators.annotation.ValidMunicipalityId;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.supportmanagement.api.model.errand.NamespacedErrand;
import se.sundsvall.supportmanagement.filter.OpenToTokenCaller;
import se.sundsvall.supportmanagement.model.enums.MyErrandsRelation;
import se.sundsvall.supportmanagement.service.MyErrandsService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.ok;

@RestController
@Validated
@RequestMapping("/{municipalityId}/errands/mine")
@Tag(name = "Errands", description = "Errand operations")
class MyErrandsResource {

	static final String RELATION_VALIDATION_MESSAGE = "must be one of assigned, group or reported";

	private final MyErrandsService service;

	MyErrandsResource(final MyErrandsService service) {
		this.service = service;
	}

	@GetMapping(produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Read the errands of the caller",
		description = """
			The errands of the caller in every namespace of the municipality, each with the namespace it belongs to. \
			The caller is the ad account the request is made by. In a namespace with access control on, an errand is \
			only returned if the caller also reaches it by the rules of that namespace, and with the fields those rules \
			give them. Drafts and soft deleted errands are left out unless the filter names them. Sorted by when the \
			errands were last touched, latest first, unless a sort is given. The relation group answers with an empty \
			page for now: which groups a person belongs to is not known to the service.""",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful Operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad Request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "403", description = "Forbidden — the request is not made by an ad account", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	@OpenToTokenCaller
	ResponseEntity<Page<NamespacedErrand>> findMyErrands(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@Parameter(name = "relation",
			description = "What ties the errands to the caller: assigned to them, assigned to a group of theirs and to no person, or reported by them",
			schema = @Schema(allowableValues = {
				"assigned", "group", "reported"
			})) @NotNull @Pattern(regexp = MyErrandsRelation.VALUES_REGEXP, message = RELATION_VALIDATION_MESSAGE) @RequestParam final String relation,
		@Parameter(description = "Syntax description: [spring-filter](https://github.com/turkraft/spring-filter/blob/85730f950a5f8623159cc0eb4d737555f9382bb7/README.md#syntax)",
			example = "status:'ONGOING' and created>'2022-09-08T12:00:00.000+02:00'",
			schema = @Schema(implementation = String.class)) @Nullable @Filter final FilterNode filter,
		@ParameterObject final Pageable pageable) {

		return ok(service.findMyErrands(municipalityId, MyErrandsRelation.fromValue(relation).orElseThrow(), filter, pageable));
	}
}
