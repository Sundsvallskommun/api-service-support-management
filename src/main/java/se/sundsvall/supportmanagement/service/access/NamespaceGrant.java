package se.sundsvall.supportmanagement.service.access;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;
import se.sundsvall.supportmanagement.model.enums.ErrandField;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

/**
 * What one user holds in one namespace at one access level, resolved without an errand in hand.
 * <p>
 * Errands are reached by three routes. Through the labels of the user, which cover an errand at the level asked for or
 * only at limited read, and through reporting, which reaches the errands the user reported whatever the labels say.
 * Each route comes with what the user may read of an errand reached by it: on the label route the roles of the user
 * restrict a covered errand, on the limited route what the namespace exposes for a limited read, on the reporter route
 * its reporter fields. A route that is null is closed at the level; a route that is open but empty (no labels, no ad
 * account) reaches nothing.
 * <p>
 * The labels of a level are a subset of those of every level below it, so the limited route covers the errands of the
 * label route as well. Two routes reaching the same errand is no contradiction: each says what may be read there, and
 * the narrower of them is always safe.
 * <p>
 * Built from one configuration and one snapshot, so that every question about the user is answered from the same
 * moment. The specification guarding the database, the check made in memory, the mapping of an errand and the search
 * of the index are all renderings of this, and none of them decides anything of its own.
 *
 * @param enforced      false when the namespace does not enforce access control, in which case every errand is
 *                      reached in full and every route is null
 * @param labels        the label route, null when the labels grant nothing at the level
 * @param limitedLabels the labels reaching errands at limited read, with what a limited read exposes. Null when the
 *                      labels grant nothing at limited read, or when the level asked for is above read, since
 *                      nothing is written on the strength of a limited read
 * @param reporter      the reporter route, null when the namespace grants reporters nothing. Resolved at limited read
 *                      for a level at or below read, as the limited route is, since an errand a reporter reaches
 *                      at limited read is an errand they reach
 */
public record NamespaceGrant(boolean enforced, LabelRoute labels, LabelRoute limitedLabels, ReporterRoute reporter) {

	public static final NamespaceGrant UNRESTRICTED = new NamespaceGrant(false, null, null, null);

	/**
	 * @param labels    the labels through which the user reaches errands, an errand being reached when every access label
	 *                  of it is among them
	 * @param readable  what the user may read of an errand the labels cover, null when nothing restricts them
	 * @param resources the errand scoped resources the user reaches on every errand this route reaches. A resource is
	 *                  guarded on its own, so reaching an errand is not reaching what hangs off it: a namespace extends
	 *                  a limited read to the resources it names and no others
	 */
	public record LabelRoute(Set<MetadataLabelEntity> labels, Map<ErrandField, Set<String>> readable, Set<ProtectedResource> resources) {

		public boolean reachesAnything() {
			return !labels.isEmpty();
		}
	}

	/**
	 * @param adAccount the ad account whose reported errands are reached
	 * @param readable  what the user may read of an errand they reported and the labels do not cover
	 * @param resources the errand scoped resources the namespace grants its reporters at the level
	 */
	public record ReporterRoute(String adAccount, Map<ErrandField, Set<String>> readable, Set<ProtectedResource> resources) {}

	/**
	 * The errand projection: every errand the grant reaches, without what may be read of them. The limited route is part
	 * of it, since an errand reached at limited read is reached.
	 */
	public AccessScope scope() {
		if (!enforced) {
			return AccessScope.UNRESTRICTED;
		}
		final var reaching = isNull(limitedLabels) ? labels : limitedLabels;
		return new AccessScope(true, isNull(reaching) ? null : reaching.labels(), isNull(reporter) ? null : reporter.adAccount());
	}

	/**
	 * The errands one route of the grant reaches, which is what a search filters each of its clauses on.
	 */
	public static AccessScope scopeOf(final LabelRoute route) {
		return new AccessScope(true, isNull(route) ? null : route.labels(), null);
	}

	/**
	 * The errands the user reported, when the namespace grants its reporters anything at the level.
	 */
	public AccessScope reporterScope() {
		return new AccessScope(true, null, isNull(reporter) ? null : reporter.adAccount());
	}

	/**
	 * One route of the grant, with the errands it answers for and what may be read of them.
	 *
	 * @param scope     the errands the route reaches
	 * @param excluded  errands to leave out of it although the scope reaches them, because another route holds them at a
	 *                  level exposing something else. Null when there are none
	 * @param readable  what may be read of an errand of the route, null when nothing restricts it
	 * @param resources the errand scoped resources reached on every errand of the route
	 */
	public record Route(AccessScope scope, AccessScope excluded, Map<ErrandField, Set<String>> readable, Set<ProtectedResource> resources) {}

	/**
	 * The routes errands are looked for on, widest first: the errands the labels cover at read, those they cover at
	 * limited read, and those the user reported. A route the grant does not open is left out, and so is one reaching
	 * nothing. Only for a grant that is enforced, and one resolved at read, since the first route otherwise holds errands
	 * at less than the fields it comes with.
	 */
	public List<Route> routes() {
		final var routes = new ArrayList<Route>();
		final var covered = nonNull(labels) && labels.reachesAnything() ? scopeOf(labels) : null;
		final var limited = nonNull(limitedLabels) && limitedLabels.reachesAnything() ? scopeOf(limitedLabels) : null;

		if (nonNull(covered)) {
			routes.add(new Route(covered, null, labels.readable(), labels.resources()));
		}
		if (nonNull(limited)) {
			// The labels of a level are a subset of those below it, so the limited route reaches the covered errands as
			// well - and those are held at the level, not at limited read. Leaving them out is what keeps a limited read
			// from widening what may be searched of an errand the user holds in full.
			routes.add(new Route(limited, covered, limitedLabels.readable(), limitedLabels.resources()));
		}
		if (nonNull(reporter)) {
			// The same holds for the errands the user reported: the reporter fields are what the mapper gives an errand
			// neither label set covers, so the route may only reach those. Reaching the covered errands too would let a
			// search match on a field the mapper then leaves out of the answer, which is the hit telling what the field
			// holds. The limited labels are a superset of the ones at read, so leaving them out leaves the covered errands
			// out as well.
			routes.add(new Route(reporterScope(), nonNull(limited) ? limited : covered, reporter.readable(), reporter.resources()));
		}

		return List.copyOf(routes);
	}

	/**
	 * Whether any route of the grant reaches sent in resource. What a search may search of it is settled per route, see
	 * {@link LabelRoute#resources()}.
	 */
	public boolean reaches(final ProtectedResource resource) {
		return !enforced || Stream.of(isNull(labels) ? null : labels.resources(), isNull(limitedLabels) ? null : limitedLabels.resources(), isNull(reporter) ? null : reporter.resources())
			.filter(java.util.Objects::nonNull)
			.anyMatch(resources -> resources.contains(resource));
	}
}
