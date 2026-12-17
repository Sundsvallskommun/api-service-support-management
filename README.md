# SupportManagement

_Provides features for managing cases related to support related functions. It includes functionalities such as
creating, updating, and tracking errand statuses and progress._

## Getting Started

### Prerequisites

- **Java 25 or higher**
- **Maven**
- **MariaDB**
- **OpenSearch** (optional, only for [Errand Search](#errand-search))
- **Docker or Podman** (for the integration tests, which use Testcontainers)
- **Git**
- **[Dependent Microservices](#dependencies)**

### Installation

1. **Clone the repository:**

   ```bash
   git clone git@github.com:Sundsvallskommun/api-service-support-management.git
   cd api-service-support-management
   ```
2. **Configure the application:**

   Before running the application, you need to set up configuration settings.
   See [Configuration](#Configuration)

   **Note:** Ensure all required configurations are set; otherwise, the application may fail to start.

3. **Ensure dependent services are running:**

   If this microservice depends on other services, make sure they are up and accessible.
   See [Dependencies](#dependencies) for more details.

4. **Build and run the application:**

   ```bash
   mvn spring-boot:run
   ```

## Dependencies

This microservice depends on the following services:

- **EmailReader**
  - **Purpose:** Reads e-mails sent to mailboxes and provides them for processing by SupportManagement and other
    systems.
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-email-reader)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **Employee**
  - **Purpose:** Used for reading employee information.
  - **Repository:** Not available at this moment.
  - **Additional Notes:** Employee is a API serving data
    from [Metadatakatalogen](https://utveckling.sundsvall.se/digital-infrastruktur/metakatalogen).
- **Eventlog**
  - **Purpose:** Used for logging errand events and reading them back as the history of the errand
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-eventlog)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **Messaging**
  - **Purpose:** Used to send communications to stakeholders via E-mail, SMS or Open-E Webmessage
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-messaging)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **Notes**
  - **Purpose:** Provides functionality for storing and retrieving notes linked to an organization or a citizen.
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-notes)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **WebMessageCollector**
  - **Purpose:** Reads web messages sent to open-E and provides them for processing by SupportManagement and other
    systems.
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-web-message-collector)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **Relation**
  - **Purpose:** Used to fetch, create and remove relations (linked errands, referrals, handovers and conversations)
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-relations)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **AccessMapper**
  - **Purpose:** Provides functionality for fetching access restrictions per user (optional setting per namespace).
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-access-mapper)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **Citizen**
  - **Purpose:** Used for reading citizen information.
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-citizen)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **JsonSchema**
  - **Purpose:** Provides functionality for validating JSON data against predefined schemas.
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-json-schema)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **MessageExchange**
  - **Purpose:** Provides functionality for handling message conversations and messages.
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-message-exchange)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **MessagingSettings**
  - **Purpose:** Used for fetching messaging settings per municipality.
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/api-service-messaging-settings)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **pw-alkt**
  - **Purpose:** Runs the case handling processes (Operaton) for alcohol and tobacco permits. SupportManagement
    delivers errand events to it, and it reports the state of its processes back. Only needed for namespaces that run
    processes — see [Process Integration](#process-integration).
  - **Repository:** [Link to the repository](https://github.com/Sundsvallskommun/pw-alkt)
  - **Setup Instructions:** Refer to its documentation for installation and configuration steps.
- **Telia ACE**
  - **Purpose:** Telia's contact centre platform. Errands that EmailReader creates or updates are delivered to it as
    work items with a link to the errand. Only used for namespaces with `teliaAceWorkItemEnabled` and
    `teliaAceWorkItemBaseUrl` in their namespace config, and only while `scheduler.telia-ace-work-item.enabled` is
    `true` (default `false`).
  - **Repository:** Not applicable, an external service provided by Telia.
  - **Additional Notes:** Called with HTTP basic authentication rather than OAuth2. The service starts without it being
    configured, and deliveries fail until it is.

Ensure that these services are running and properly configured before starting this microservice.

## API Documentation

Access the API documentation via Swagger UI:

- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI specification:** [http://localhost:8080/api-docs](http://localhost:8080/api-docs) (JSON) and
  [http://localhost:8080/api-docs.yaml](http://localhost:8080/api-docs.yaml) (YAML)

Alternatively, refer to the `openapi.yaml` file located in `src/test/resources/api` for the OpenAPI specification.

## Usage

### API Endpoints

Refer to the [API Documentation](#api-documentation) for detailed information on available endpoints.

### Example Request

```bash
curl -X GET http://localhost:8080/2281/MY_NAMESPACE/errands/b82bd8ac-1507-4d9a-958d-369261eecc15/communication
```

## Configuration

Configuration is crucial for the application to run successfully. Ensure all necessary settings are configured in
`application.yml`.

### Key Configuration Parameters

- **Server Port:**

  ```yaml
  server:
    port: 8080
  ```
- **Database Settings:**

  ```yaml
  spring:
    datasource:
      url: jdbc:mariadb://localhost:3306/your_database
      username: your_db_username
      password: your_db_password
  ```
- **External Service URLs:**

  ```yaml
  integration:
    accessmapper:
      url: http://dependency_service_url
    citizen:
      url: http://dependency_service_url
    emailreader:
      url: http://dependency_service_url
    employee:
      url: http://dependency_service_url
    eventlog:
      url: http://dependency_service_url
    json-schema:
      url: http://dependency_service_url
    messageexchange:
      url: http://dependency_service_url
    messaging:
      url: http://dependency_service_url
    messaging-settings:
      url: http://dependency_service_url
    notes:
      url: http://dependency_service_url
    pw-alkt:
      url: http://dependency_service_url
    relation:
      url: http://dependency_service_url
    telia-ace:
      url: http://dependency_service_url
      username: the-username
      password: the-password
    web-message-collector:
      url: http://dependency_service_url

  spring:
    security:
      oauth2:
        client:
          provider:
            accessmapper:
              token-uri: http://dependency_service_token_url
            citizen:
              token-uri: http://dependency_service_token_url
            emailreader:
              token-uri: http://dependency_service_token_url
            employee:
              token-uri: http://dependency_service_token_url
            eventlog:
              token-uri: http://dependency_service_token_url
            json-schema:
              token-uri: http://dependency_service_token_url
            messageexchange:
              token-uri: http://dependency_service_token_url
            messaging:
              token-uri: http://dependency_service_token_url
            messaging-settings:
              token-uri: http://dependency_service_token_url
            notes:
              token-uri: http://dependency_service_token_url
            pw-alkt:
              token-uri: http://dependency_service_token_url
            relation:
              token-uri: http://dependency_service_token_url
            web-message-collector:
              token-uri: http://dependency_service_token_url
          registration:
            accessmapper:
              client-id: the-client-id
              client-secret: the-client-secret
            citizen:
              client-id: the-client-id
              client-secret: the-client-secret
            emailreader:
              client-id: the-client-id
              client-secret: the-client-secret
            employee:
              client-id: the-client-id
              client-secret: the-client-secret
            eventlog:
              client-id: the-client-id
              client-secret: the-client-secret
            json-schema:
              client-id: the-client-id
              client-secret: the-client-secret
            messageexchange:
              client-id: the-client-id
              client-secret: the-client-secret
            messaging:
              client-id: the-client-id
              client-secret: the-client-secret
            messaging-settings:
              client-id: the-client-id
              client-secret: the-client-secret
            notes:
              client-id: the-client-id
              client-secret: the-client-secret
            pw-alkt:
              client-id: the-client-id
              client-secret: the-client-secret
            relation:
              client-id: the-client-id
              client-secret: the-client-secret
            web-message-collector:
              client-id: the-client-id
              client-secret: the-client-secret
  ```

  Telia ACE authenticates with HTTP basic authentication and therefore has no entry under `spring.security.oauth2`.

### Database Initialization

The project is set up with [Flyway](https://github.com/flyway/flyway) for database migrations. Flyway is disabled by
default so you will have to enable it to automatically populate the database schema upon application startup.

```yaml
spring:
  flyway:
    enabled: true
```

- **No additional setup is required** for database initialization, as long as the database connection settings are
  correctly configured.

### Metadata validation

Each namespace keeps its own metadata - statuses, categories and types, roles, contact reasons, resolution codes and
more - under `/{municipalityId}/{namespace}/metadata/...`, most of it gathered in the combined metadata response at
`GET /{municipalityId}/{namespace}/metadata`. Whether the values sent on errands are held to that metadata is decided
per type in the namespace config, with `PATCH /{municipalityId}/{namespace}/namespace-config/validation/{type}`, and
`GET .../namespace-config/validation` reads the current settings. A type without a setting is not validated. Where
validation is on, a value is held to the names registered for the namespace, case ignored.

Resolution codes follow the same rule under the type `RESOLUTION_CODE`, for the `resolution` of an errand and for the
resolution a handover closes the source errand with, which is held to the codes of the source namespace. The `name` of
a code is the key the `resolution` of an errand holds: it is unique within the namespace and cannot be changed, and a
code used by any errand, soft deleted ones included, can only be deprecated, not deleted. A deprecated code is still
accepted - being deprecated only tells a client not to offer it any longer. An empty value clears the resolution.

Register the values errands already hold before turning validation of `RESOLUTION_CODE` on, as deprecated codes if
they are no longer to be offered: once it is on, a resolution that is not registered is answered with 400 even when it
is sent again on an errand that already holds it.

### Errand Search

`GET /{municipalityId}/{namespace}/errands/search` searches an OpenSearch index that
[Hibernate Search](https://hibernate.org/search/) keeps in step with the errands and everything attached to them:
stakeholders, parameters, JSON parameters, labels, external tags, contact reason, attachments (file name and MIME type),
phases, measures, decisions, statements, investigations, communications and the notes stored in this service.
The notes are searched under `notes.`: `notes.subject`, `notes.body`, `notes.role`, `notes.category`,
`notes.createdBy`, `notes.modifiedBy`, `notes.created`, `notes.modified`, and of their participants
`notes.participants.name`, `notes.participants.organizationName`, `notes.participants.externalIdType`,
`notes.participants.externalId` and `notes.participants.role`. The notes of the notes service, read through `/notes`,
are not in the index.
The `query` parameter is a Lucene query string, documented in full on the endpoint in the API documentation.
Drafts are left out of a search and of a count, as they are left out of the listing, unless the query names `lifecycle`:
`lifecycle:DRAFT` finds them.

Search is off unless the environment has an OpenSearch instance. The search, count and reindex endpoints answer 503
while it is off or while the cluster cannot be reached, and a query OpenSearch cannot parse is answered with 400:

```yaml
spring:
  jpa:
    properties:
      hibernate:
        search:
          enabled: true
          backend:
            hosts: my-opensearch:9200
```

`GET /{municipalityId}/{namespace}/errands/search/count` answers the same query with a number instead of the errands,
and with `groupBy` divides that number over one column: `status`, `resolution`, `channel`, `priority`, `category`,
`type`, `reporterUserId`, `assignedUserId` or `assignedGroupId`. One column at a time, and only the single valued ones -
labels, parameters and JSON parameters would put an errand in several buckets and make the buckets add up to more than
the count beside them. Every one of these columns is indexed lowercased, so the casing has to be
recovered: `status`, `category`, `type` and `resolution` come back as the metadata of the namespace names them -
`resolution` by its resolution codes, deprecated ones included - and a value the metadata does not know is answered with
as the index holds it; `priority` is an enum of this API rather than namespace metadata, so its casing comes from the
enum. `channel` and the three identifier columns have no catalogue behind them, and are answered lowercased -
recovering what was written would mean indexing them a second time without the normalizer, which is only worth doing if
a client needs the exact value.

A breakdown accounts for every errand the count counted - its buckets, `withoutValue` and `withheld` add up to the count -
and that count is the count of the search however it is divided up: a client filters with a search and asks for the
breakdown of the same filter, so the two endpoints may not disagree on what was counted. The breakdown itself is counted over the routes of the grant that may read the column: a route that
may not read it contributes no bucket rather than refusing the request, which is what keeps a namespace excepting its
reporters from losing grouping altogether. What the buckets do not add up to is accounted for beside them, and the two
reasons are kept apart: `withoutValue` counts the errands carrying nothing in the column, `withheld` the errands on a
route that may not read it - of those nothing further is said, not even whether they carry a value, that being a fact
about the column as much as a value is. Every groupable column holds at most one value, which is what makes those
subtractions exact.

The index cannot narrow an aggregation on its own - it filters one only inside a nested object - so where the routes
differ the breakdown is a search of its own over the routes that may read the column, and its count is what tells the two
apart. Where every route may read it, which is every grant that restricts nothing, that is the search already made and
the count asks the index nothing further. And a column dividing the search over more than
`search.max-group-buckets` (a hundred) values is refused with 400 rather than answered with the largest buckets: a
breakdown adding up to less than the number printed beside it, with nothing saying by how much, is worse than no
breakdown.

The count is cheap where the search is not: nothing is fetched and no page is mapped, which is what the search spends its
time on. Asking for a breakdown adds one aggregation to that search, and a second count only where the routes of the
grant differ on whether the column may be read at all. It is held to the grant exactly as the search is: the query is
refused where the search of it would be refused, while the column it groups by refuses nothing - what a route may not
read, it does not divide up.

What the count does not do is ask the database afterwards. The search does, because an index write lost while OpenSearch
was away could otherwise answer for labels an errand no longer carries, but a count never loads the errands it counts.
So while the index is behind the database the number can be off by an errand or two - a number, never the content of
anything - and the nightly rebuild settles it. The endpoint says so.

A query is at most 2000 characters, and a search that has not answered within `search.timeout` (ten seconds by
default) is given up on with 504. A query string may ask for work the index cannot do cheaply - a wildcard open at both
ends, a regular expression, a fuzzy term over many fields - and one client asking for it is not allowed to take the
cluster away from everyone else. The syntax stays as it is, since searching by a word with anything on either side of it
is what the endpoint is for. A page reaching beyond `search.max-result-window` (10000 results) is refused with 400, as is
sorting on a property the search cannot sort on.

One index holds every municipality and namespace, and a search is filtered on the same two fields the database filters
on. The namespace is indexed lowercased, because the database compares it under a case insensitive collation: matching it
case sensitively answered nothing for a namespace whose errands the listing found by another casing, and left the
documents of one casing behind when a rebuild removed another.

The index is written over from the database every night at 01:00, a namespace at a time and each as a job of its own,
so that what indexing missed does not stay missed - `scheduler.search-reindex`, guarded by the same lock as the rebuild
endpoints, so one instance does it and a manual rebuild and the nightly one never overlap. A namespace whose rebuild
fails is passed and the rest go on; what failed is reported by the scheduled job at the end. It is switched off with
`scheduler.search-reindex.enabled: false`, and does nothing where search is off. Nothing is rebuilt when the service
starts: a deploy leaves the index as it is and only brings the mapping up to date. A deploy that adds to what is written
into the index - a field added, a binder changed - is put right by the nightly rebuild, and until then the errands
indexed before it answer by what they were written with.

A rebuild of a namespace writes its errands anew first and then removes the documents of the namespace it did not write,
which are those of errands no longer in the database. Every document carries when it was written (`indexedAt`), and the
removal takes what was written before the rebuild started. So the namespace is searched as it was while the rebuild is
under way rather than emptied first, and an errand that cannot be written - the index refusing its document - fails the
job with its id and leaves the namespace as it was. The removal runs as a task of the cluster, and one not done within
`search.reindex.sweep-timeout` (ten minutes) is cancelled and fails the job.

Some changes leave the documents already in the index wrong without a rebuild of a namespace being able to put them
right: a field whose type or analysis changes, which the mapping refuses, and a change of where something is written or
of a dynamic template in `search-mapping.json`, which the mapping takes without a word. Those need the whole index
dropped and rebuilt by `POST /search/reindex`. The first is found when the service starts and the mapping is refused.
The second is declared: the layout of the index is kept in the `_meta` of its mapping, and a change of that kind raises
`ErrandIndex.LAYOUT_VERSION`. Either way `/actuator/health` reports `openSearch` as `RESTRICTED` with the reason under
`fullReindexWanted` until the full rebuild has been done - which is how a deploy to test says that the deploy to
production wants one. Until then the index is not what the service writes: documents of the new layout may be refused
by the old mapping, so errands saved meanwhile are missing from search and the nightly rebuild fails, and searches by
what moved find nothing. Nothing is lost, as the full rebuild writes everything from the database, so it is run right
after the deploy. What the health says is found out by each pod for itself, so once the full rebuild is done the pods
are restarted to stop reporting it. The same indicator reports the number of fields the mapping holds against
`index.mapping.total_fields.limit`, and turns `RESTRICTED` at 80 percent: every JSON parameter path of every namespace
is a field of its own, and a document bringing a field beyond the limit is refused.

The database is the source of truth and the index is disposable. Indexing follows every commit without holding the
request up, so an OpenSearch that cannot be reached is logged and never fails a request, and the index schema is created
after startup rather than during it, so the service starts without OpenSearch. Whatever the index missed is put right by
`POST /{municipalityId}/{namespace}/errands/search/reindex`, which rebuilds that namespace from the database in the
background and answers with the job it reports against, followed through `GET /{municipalityId}/{namespace}/jobs/{jobId}`.
`GET /{municipalityId}/{namespace}/jobs` lists the jobs of a namespace, of every kind, optionally narrowed by `status` and
`type`; both are held to the namespace configuration grant. A job that has ended is kept for `job.retention` (ninety
days) and then removed by the hourly maintenance of the job table. The whole index is rebuilt by `POST /search/reindex`, which belongs to no namespace because it empties the
search of all of them, and which asks that the caller may administer every namespace that enforces access control. Errands created before
search was introduced are indexed the same way. Where search is on, `/actuator/health` reports the cluster under
`openSearch`.

Locally, an instance is one command away:

```bash
docker run -p 9200:9200 -e discovery.type=single-node -e DISABLE_SECURITY_PLUGIN=true -e DISABLE_INSTALL_DEMO_CONFIG=true opensearchproject/opensearch:3.6.0
```

Where a namespace enforces access control, it applies to the query, not only to the answer: a query naming what the
user may not read - a field of a resource their labels do not reach (communications, decisions and so on), a field of
the errand their roles keep from them, or a key of a parameter or JSON parameter their roles do not grant - is refused
with 403, since a hit or a miss would tell what the field holds. The same goes for sorting on such a field, and free
text looks only in what is open. A wildcard in a field name, and a query that cannot be read in full, are refused with
403 too where a route is restricted, since neither can be checked field by field.
A resource is reached whole or not at all: roles restrict the fields of the errand, not the fields of what hangs off it,
so a role keeping the description of an errand from a user leaves the body of its communications searchable to them.

An errand is searched by what the user may read of it, and that differs with how they hold it. So a search is a clause
per route of the grant - errands the labels cover, errands they cover at limited read only, errands the user reported -
each with its own errands and its own fields, and the clauses are unioned. A query only one route can answer is answered
from that route rather than refused, and refused only when no route can. The rebuild endpoint is held to the namespace
configuration grant.

The label rule is "every access label of the errand is among those the user holds". An index cannot ask whether all
values of a field lie within a set, but it can ask how many of them do, so the number to reach is written beside them -
`accessLabelCount`, as many as the errand carries - and the filter asks for at least that many, which is the same
question. It needs nothing but the labels of the user: no list of the namespace's labels, nothing cached that could be
stale, and a label nobody has heard of yet keeps an errand out rather than letting it through.

An errand carrying no access labels is reached by everyone holding a label, as in the database, and is asked for
separately, since a count of none satisfies no covering query whatever it is counted against. A user holding no labels
reaches nothing at all, that errand included, which is the database's answer too.

How the pieces hold together, from the API to the index:

- `ErrandField` names the properties of the API model a role may be kept from; `ErrandMapper` maps each of them from the
  entity, and `ProtectedResource` names the resources guarded on their own.
- `ErrandIndex` (`integration/db/search`) names the fields of the index. The entity mapping declares its fields under
  those names, and `ErrandField` and `ProtectedResource` bind to them, so a renamed field is a compile error rather than
  an empty search. `ErrandIndexModel` reads the rest from Hibernate Search and checks every declared name against the
  index when the service starts. A name that does not hold switches search off on that instance - 503 from the
  endpoints, `openSearch` DOWN with the reason - rather than keeping the service from starting, since the bindings are
  what access control is rendered from and nothing else the service does depends on them.
- `NamespaceGrant` (`service/access`) is what a user holds in a namespace: the label route, the limited-read route and
  the reporter route, each with what may be read on it and the resources it reaches. `NamespaceGrantResolver` decides it from the namespace
  configuration and one snapshot of the access mapper; `AccessControlService` fetches those, enforces the decision and
  loads errands; `ErrandAccessSpecifications` renders it for the database.
- `service/search` renders the same grant for the index: `SearchableFields` says what a route may search,
  `QueryScanner` what a query names (read by Lucene's classic query parser, the one OpenSearch reads `query_string` with), `ErrandSearchAccess` puts the two together, `ErrandSearchPredicates` builds the
  query. `SearchableFields` is an allow-list on purpose: a name is searchable only where it is bound to a field or a
  resource the route reaches, so a name nobody thought of is refused instead of permitted. `service/search/index` is the index itself: rebuild, schema, health, and the one facade (`SearchIndexing`) the
  services writing the database may use.

JSON parameters are indexed as they come, every scalar as text with a keyword twin under `.raw`, which is what makes
them searchable by path without a schema. One index holds every namespace, and a field of it is either a value or an
object, so a key whose value is a plain value in one errand and an object in another - two namespaces with schemas of
their own, a schema allowing either, an array holding both - could not both be mapped. Every scalar is therefore written
one step below its path, under `_v`: `{"owner": "Anna"}` is indexed as `jsonParameters.<key>.owner._v`, so every path is
an object whatever the JSON holds at it. A search names the path as the JSON has it - `jsonParameters.vehicle.owner`,
`jsonParameters.vehicle.owner.raw` - and the service looks in the value below it; a wildcard in a field name that may
reach into the JSON parameters, `*.supplier`, asks for both. A JSON property named `_v` itself is the one shape that can
still clash. In an array of objects the fields of one object are not kept apart from those of the next, as is the way
of the index: `owner.name:anna AND owner.city:umeå` finds an errand where Anna lives in Sundsvall and someone else in
Umeå. Values longer than 8191 characters have no keyword twin, only their words. The index allows 5000 fields, and every
path of every namespace is one; the health of the service turns `RESTRICTED` at 80 percent of that.

The integration tests start one of their own through Testcontainers.

### Subscriber Notifications

The `process_notification_dispatch` job (`scheduler.notification-dispatch.*`) delivers the events of an errand to its
subscribers on the channels their subscriptions route them to:

|  Channel   |                                          Delivered as                                          |                                                               Recipient                                                                |
|------------|------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------|
| `INTERNAL` | A subscriber notification, read through `subscriber-notifications`                             | The subscriber                                                                                                                         |
| `EMAIL`    | One email per subscriber and run, naming each errand and what happened to it                   | The channel's destination, or the email address of the employee when it has none                                                       |
| `SMS`      | One sms per subscriber and run, only naming the errands (at most five) and linking to each one | The channel's destination (an MSISDN, e.g. `+46701234567`), or the mobile number of the employee when it has none, made into an MSISDN |

Email and sms are written to an outbox together with the rest of the dispatch and sent at the end of the same run, so
a failure to send is retried on the next run. Sms costs money and is therefore opt-in per namespace:
`smsNotificationsEnabled` in the namespace config has to be set for anything to be texted, otherwise events routed to
sms are not delivered on that channel. Links require `baseUrl` in the namespace config, and the sender name of an sms
is set by `scheduler.notification-dispatch.sms.sender` (3–11 characters).

### Errand Purge

The `purge_errands` job (`scheduler.errand-purge.*`) runs every night at 04:00 and permanently deletes the errands that
have been left untouched for longer than the retention of their namespace, soft deleted ones included. How long errands
are kept is set per namespace as `errandRetentionInDays` in the namespace config. A namespace that sets none keeps its
errands for good. An errand is dated by `touched`, which every insert and update sets, and one without it is never
purged. Along with the errand go everything hanging off it, its revisions included, and what it
reached into in neighbouring services: its notes, its conversations in MessageExchange and its relations. In a
namespace running a process, the process is told of every errand removed.

- **Bounds:** a retention shorter than `errand.purge.minimum-age` (`P2Y`, 730 or 731 days), or longer than 3650 days,
  is answered with 400 when the namespace config is saved. A shorter retention that reaches the database some other
  way is passed by the job and reported as failed.
- **Time budget:** the job starts no new errands once `errand.purge.time-budget` (`PT3H`) has passed, counted from when
  it starts and shared by every namespace. The rest, including namespaces it did not reach, is left to the next night,
  so a backlog is worked off over several nights. Errands that cannot be removed are passed and do not hold up the rest.
- **Access control:** a namespace under access control is purged as any other. Only those who may administer a
  namespace can set its retention.
- **Follow-up:** each namespace is purged as a job of its own, of type `ERRAND_PURGE`, read through
  `GET /{municipalityId}/{namespace}/jobs`. A namespace whose purge did not complete, completed with errands it could
  not remove, or was passed because a purge was already running, turns the health indicator `purge_errands`
  `RESTRICTED`, with the namespaces and the reasons under `Reason`. The other namespaces are purged all the same.

### Additional Notes

- **Application Profiles:**

  Use Spring profiles (`dev`, `prod`, etc.) to manage different configurations for different environments.

- **Logging Configuration:**

  Adjust logging levels if necessary.

## Access Control

Access control is **opt-in per namespace** and inert by default. The `accessControl` flag on the namespace config is
the master switch: while it is `false`, none of the machinery below applies and every caller sees every errand in the
namespace.

### The two authorities

The system answers two different questions from two different sources, and keeping them apart is the key to reading
the rest of this section:

> **The access mapper answers "what may this AD identity do".**
> **Namespace config answers "what may a non-AD role do on its own errand".**

A case officer exists in AD, so the access mapper supplies everything for them: which errands they see, which
sub-resources they may reach, and which role governs the payload they get back. A reporter typically holds no
access-mapper groups — no labels, no patterns — so none of it applies to them, and their grants live in namespace config
instead.

The two never conflict. Namespace config only adds access where the access mapper is silent by construction, so a case
officer who also happens to have reported an errand keeps their officer entitlements untouched.

### Access levels

Three levels, ordered `LR < R < RW`:

| Level |                            Meaning                            |
|-------|---------------------------------------------------------------|
| `LR`  | Limited read — the errand is visible, but trimmed (see below) |
| `R`   | Read                                                          |
| `RW`  | Read and write                                                |

Every read guard in the service layer requires **at least `LR`**. That makes limited read a floor rather than a dead
end: a namespace can widen `LR` all the way up to `R` by extending the resources and fields it covers. The exceptions
are processes, process activities and the handover preview, which require `R` and cannot be reached at limited read.

### Access mapper group types

The access mapper is queried per AD identity with three group types. Label and resource entries carry ant-style
patterns and a level:

|    Type    |                        Patterns match against                         |                    Governs                     |
|------------|-----------------------------------------------------------------------|------------------------------------------------|
| `label`    | metadata label resource paths                                         | Which errands are visible / writable (Layer A) |
| `resource` | `ProtectedResource` paths                                             | Which sub-resources are reachable (Layer B)    |
| `role`     | role names, matched exactly regardless of case (the level is ignored) | Which fields come back (Layer C)               |

### The three layers

**Layer A — visibility and write filtering.** A JPA specification restricts which errands come back and whether a
write is allowed, based on the caller's label grants. Labels are held against the errand's *access labels*: the labels
it wears, less every label that is an ancestor of another one, so the most specific labels decide. An errand carrying
no access labels is reached by everyone holding at least one label at the required level, and a caller holding no
labels reaches no errand through labels at all. The labels an errand is given must belong to its own namespace and municipality; `POST` and `PATCH` answer `400`
otherwise, since a label brings its access rules along.

The level a label grant must reach depends on *what* is being written. `RW` is demanded for the errand itself, which is
what the labels are held against. For a resource **of** the errand the resource grant carries the write and the labels
only have to reach the errand at `R` — so a caller holding a category at read, plus `errand/conversation/message` at
`RW`, may post a message while `PATCH /errands/{errandId}` stays refused. That split needs a second axis to be doing
the restricting, so it applies only while `resourceAccessControl` is on; with it off the labels are all there is and
carry the write themselves, exactly as before. A write is never permitted on an errand the caller's labels only hold
at `LR`; the reporter route is decided by `reporterAccess` alone.

**Layer B — resource entitlement.** Which sub-resources the caller may reach, from the access mapper's `resource`
groups. Gated by the `resourceAccessControl` flag: while it is `false`, resources are unrestricted and only labels
apply. This exists so a namespace can enable `accessControl` before the access mapper has any `resource` groups
configured, without every sub-resource turning into a 403.

**Layer C — field mapping.** Which fields of the errand payload are returned. `roleBasedMapping` governs the *role*
restrictions only: while it is `false` no role trims anything, but an errand the caller only has limited read for is
still trimmed, since limited read may never silently mean full read. The same grants bind writes: a `PATCH` naming a
field the caller is not served, or a key they cannot read, is refused with 403. A key held to read may be sent back
unchanged but not changed, and keys the caller cannot change are kept as they are when a collection is replaced.

### Resource taxonomy

`ProtectedResource` gives every guarded resource a hierarchical path, which is what access-mapper `resource` patterns
are matched against with `AntPathMatcher`. Note that `errand/**` matches `errand` itself as well as everything beneath
it, so one pattern really does grant the whole errand tree. Where several patterns match, the most permissive wins.

|               Constant                |                                                                                                                                                                             Path                                                                                                                                                                              |
|---------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `ERRAND`                              | `errand`                                                                                                                                                                                                                                                                                                                                                      |
| `ATTACHMENT`                          | `errand/attachment`                                                                                                                                                                                                                                                                                                                                           |
| `COMMUNICATION`                       | `errand/communication`                                                                                                                                                                                                                                                                                                                                        |
| `COMMUNICATION_ATTACHMENT`            | `errand/communication/attachment`                                                                                                                                                                                                                                                                                                                             |
| `CONVERSATION`                        | `errand/conversation`                                                                                                                                                                                                                                                                                                                                         |
| `CONVERSATION_MESSAGE`                | `errand/conversation/message`                                                                                                                                                                                                                                                                                                                                 |
| `CONVERSATION_ATTACHMENT`             | `errand/conversation/attachment`                                                                                                                                                                                                                                                                                                                              |
| `EVENT`                               | `errand/event`                                                                                                                                                                                                                                                                                                                                                |
| `NOTE`                                | `errand/note`                                                                                                                                                                                                                                                                                                                                                 |
| `NOTE_REVISION`                       | `errand/note/revision`                                                                                                                                                                                                                                                                                                                                        |
| `PARAMETER`                           | `errand/parameter`                                                                                                                                                                                                                                                                                                                                            |
| `JSON_PARAMETER`                      | `errand/json-parameter`                                                                                                                                                                                                                                                                                                                                       |
| `MEASURE`                             | `errand/measure`                                                                                                                                                                                                                                                                                                                                              |
| `STATEMENT`                           | `errand/statement`                                                                                                                                                                                                                                                                                                                                            |
| `INVESTIGATION`                       | `errand/investigation`                                                                                                                                                                                                                                                                                                                                        |
| `DECISION`                            | `errand/decision`                                                                                                                                                                                                                                                                                                                                             |
| `NOTIFICATION`                        | `errand/notification`                                                                                                                                                                                                                                                                                                                                         |
| `PROCESS`                             | `errand/process`                                                                                                                                                                                                                                                                                                                                              |
| `PROCESS_ACTIVITY`                    | `errand/process-activity`                                                                                                                                                                                                                                                                                                                                     |
| `REVISION`                            | `errand/revision`                                                                                                                                                                                                                                                                                                                                             |
| `TIME_MEASURE`                        | `errand/time-measure`                                                                                                                                                                                                                                                                                                                                         |
| `NAMESPACE_CONFIG`                    | `namespace-config`                                                                                                                                                                                                                                                                                                                                            |
| `EMAIL_INTEGRATION_CONFIG`            | `email-integration-config`                                                                                                                                                                                                                                                                                                                                    |
| `MESSAGE_EXCHANGE_INTEGRATION_CONFIG` | `messageexchange-integration-config`                                                                                                                                                                                                                                                                                                                          |
| `METADATA_*`                          | `metadata/attachment-purpose`, `metadata/category`, `metadata/contact-reason`, `metadata/decision-outcome`, `metadata/external-id-type`, `metadata/label`, `metadata/label-classification`, `metadata/measure-type`, `metadata/note-category`, `metadata/phase`, `metadata/resolution-code`, `metadata/role`, `metadata/statement-outcome`, `metadata/status` |
| `SUBSCRIBER`                          | `subscriber`                                                                                                                                                                                                                                                                                                                                                  |
| `SUBSCRIPTION`                        | `subscriber/subscription`                                                                                                                                                                                                                                                                                                                                     |
| `SUBSCRIBER_NOTIFICATION`             | `subscriber-notification`                                                                                                                                                                                                                                                                                                                                     |

Everything from `NAMESPACE_CONFIG` down is **namespace-scoped** rather than errand-scoped — see below.

### Namespace config blocks

Three named blocks shape what a caller sees. They are named after their nature rather than made uniform, because they
do genuinely different things.

|          Block          |                   Applies when                    |                Carries                 |                Absence means                |
|-------------------------|---------------------------------------------------|----------------------------------------|---------------------------------------------|
| `limitedReadAccess`     | the caller's labels do not cover the errand fully | resources (no level) **and** fields    | the errand only, showing a built-in minimum |
| `reporterAccess`        | `reporterUserId` matches the caller               | resources (with levels) **and** fields | the reporter gets nothing                   |
| `roleFieldRestrictions` | the caller holds the role and mapping is on       | fields                                 | no restriction, so the full errand          |

`reporterAccess` **grants** — it is the only thing that lets a reporter in at all. `limitedReadAccess` is mixed: its
resources grant reach, its fields restrict the payload. `roleFieldRestrictions` can only ever narrow a payload, never
grant anything, since the caller has already cleared Layers A and B to reach the errand.

**Failing open is right for a restriction, wrong for limited read.** An unlisted role is genuinely unrestricted, which
keeps rollout incremental. Reporter fields therefore widen a restriction rather than introduce one: a caller nothing
else restricts stays unrestricted on an errand they reported, since reporting an errand may not reduce their access. But declaring an errand *limited* and then returning every field would be
self-contradictory, so limited read never resolves to empty — with no configured fields it falls back to `ID`,
`ERRAND_NUMBER`, `TITLE`, `STATUS`. Turning `roleBasedMapping` on can therefore never widen what a limited-read user
sees.

`limitedReadAccess.resources` deliberately carries **no level**, because whether an errand is limited is already
settled by the caller's labels, and within limited read a resource is simply readable or not — a resource cannot be
partially read the way a payload can be trimmed. `reporterAccess.resources` keeps levels, because a reporter may
legitimately be granted write, e.g. `CONVERSATION_MESSAGE: RW` so they can reply on their own errand.

Unlike access-mapper patterns, the resources named in namespace config are exact constants, not subtrees: granting
`CONVERSATION_MESSAGE` does not grant `CONVERSATION`, which a reporter also needs to list the conversations they reply
in, and `COMMUNICATION` does not grant `COMMUNICATION_ATTACHMENT`.

`ERRAND` is implicitly reachable on the limited path — that *is* what limited read means — so a namespace that
configures nothing behaves exactly as it did before access control existed.

A role may not be named `LIMITED` or `REPORTER`. Those are the reserved scopes the two blocks above are stored under,
so such a restriction would be read back as the namespace's limited read or reporter configuration; the config
endpoints answer 400 instead.

### Reporter identity

A caller is treated as the reporter when the `X-Sent-By` identifier is of type `adAccount` and its value equals the
errand's `reporterUserId`. A `partyId` identifier never matches, and an errand with a null `reporterUserId` never
matches anyone.

### Key-level grants

Three fields are *keyed*, meaning a grant may name individual keys instead of the whole collection:
`PARAMETERS`, `JSON_PARAMETERS` and `EXTERNAL_TAGS`. A field granted with no keys exposes all of them. A grant on a
keyed field may also carry a `level` of `R` or `RW` to hold those keys, or the whole collection, below the errand;
leaving it out follows the errand. Keys and a level are refused with 400 on a field that is not keyed, as are `LR` as a
field level, duplicate grants and a role listed twice.

These grants bind the dedicated sub-resource endpoints too, not just the errand payload — otherwise a role limited to
one parameter key could simply read every key through `/parameters`. Reads of an ungranted key return 403 and list
endpoints filter. Writes are covered on the same basis: a key you cannot read is a key you cannot write, so nobody can
overwrite or remove data they are not allowed to see.

### Namespace-scoped resources

Namespace config, integration config, metadata, subscribers, subscriptions and subscriber notifications are not
errands, so they are guarded differently: **write** endpoints require `RW` on the corresponding `ProtectedResource`
from the access mapper's `resource` groups whenever `accessControl` is on, whatever `resourceAccessControl` says. That
covers the namespace config (its `validation` and `action-config` writes included), the e-mail and message exchange
integration configs, every metadata type, and the two reindex endpoints of the search, which are guarded on
`NAMESPACE_CONFIG`. This exists so that a caller with broad errand rights cannot simply switch access control off. A
grant of `errand/**` deliberately does **not** cover `namespace-config`, `metadata/*` or `subscriber*`.

Creating an errand subscription is not checked against the errand, since subscribing a colleague is supported; instead
every notification is held to the subscriber's own access (`NOTIFICATION` at `LR`) before it is delivered, so a
subscriber is never told about an errand they cannot reach.

These guards live in the resource layer rather than the service layer, because placing them in `MetadataService`
creates a circular dependency (`metadataService → accessControlService → accessMapperService → metadataService`). The
reindex guards are the exception and sit in `ErrandReindexService`.

Reads of namespace config, integration config and metadata are not guarded. Subscribers, subscriptions and subscriber
notifications are held to **ownership**, whether or not access control is on: only the identity a subscriber
describes may change or delete it, or list and delete its subscriptions, and only the recipient may list, delete or
acknowledge a notification. Listing and reading subscribers, and creating subscribers and subscriptions, stay open.

### Worked example

```json
{
  "accessControl": true,
  "resourceAccessControl": true,
  "roleBasedMapping": true,
  "limitedReadAccess": {
    "resources": ["COMMUNICATION"],
    "fields": [
      { "field": "ID" }, { "field": "ERRAND_NUMBER" },
      { "field": "TITLE" }, { "field": "STATUS" }
    ]
  },
  "reporterAccess": {
    "resources": [
      { "resource": "ERRAND", "level": "R" },
      { "resource": "COMMUNICATION", "level": "R" },
      { "resource": "CONVERSATION_MESSAGE", "level": "RW" }
    ],
    "fields": [
      { "field": "TITLE" }, { "field": "STATUS" },
      { "field": "PARAMETERS", "keys": ["contactChannel"] }
    ]
  },
  "roleFieldRestrictions": [
    {
      "role": "FIRST_LINE_CASE_OFFICER",
      "fields": [{ "field": "TITLE" }, { "field": "STATUS" }, { "field": "STAKEHOLDERS" }]
    }
  ]
}
```

### How a request is evaluated

1. If `accessControl` is `false` for the namespace, stop — everything is permitted.
2. **Label route (Layers B and A)** — the caller's labels must cover the errand at the level the resource demands of
   them: `RW` for a write to the errand itself, or for any write while `resourceAccessControl` is off; `R` for a write
   the resource grant carries and for a read; `LR` for a read of `ERRAND` or of a resource `limitedReadAccess` lists.
   If `resourceAccessControl` is on, the access mapper's `resource` grants must also permit the target resource at the
   required level.
3. **Reporter route** — otherwise the errand is still reached if the caller is its reporter and `reporterAccess` grants
   the resource at the required level. The access mapper is not consulted on this route. If neither route reaches the
   errand, 403.
4. **Layer C** — on the way out the payload is trimmed: a limited errand uses `limitedReadAccess.fields` whatever the
   `roleBasedMapping` flag says, and otherwise the matched roles' `roleFieldRestrictions` apply if that flag is on.
   Reporter fields union on top of whichever restriction applied, and a caller no restriction applied to receives the
   full errand. A reporter none of whose labels reach the errand is held to `reporterAccess.fields` alone, falling back
   to `ID`, `ERRAND_NUMBER`, `TITLE`, `STATUS` when none are configured.

### Discovering what may be configured

The `field` and `resource` values above are published as **data**, not as an enum of the schema:

`GET /{municipalityId}/{namespace}/namespace-config/access-definition`

```json
{
  "fields": [{ "field": "PARAMETERS", "property": "parameters", "keyed": true }],
  "resources": [{ "resource": "COMMUNICATION", "path": "errand/communication", "errandScoped": true }]
}
```

Exposing a new errand field or guarding a new resource therefore leaves the published contract untouched — only this
response grows. A client configuring access reads the accepted values from here; `keyed` tells it whether `keys` and a
`level` may be given for a field, and `property` and `path` connect a configured value to how the access of an errand
reports it.

The values are still enforced: the request models remain typed by the enums internally, so an unknown value is refused
with a 400 exactly as before — only the published schema says `string` rather than listing the constants.

### Asking what a caller may do

`GET /{municipalityId}/{namespace}/errands/{errandId}/access` reports the outcome of the evaluation above for one
errand, so a client can render only the controls the caller's next request would be allowed to make — including whether
a jsonSchema driven form is editable before any data has been saved to it, which inspecting the errand cannot answer.

```json
{
  "level": "R",
  "fields": [
    { "field": "title", "level": "R" },
    { "field": "parameters", "level": "RW", "allKeys": false,
      "keys": [{ "key": "granted-key", "level": "RW" }, { "key": "readonly-key", "level": "R" }] },
    { "field": "jsonParameters", "level": "R", "allKeys": true, "keys": [] }
  ],
  "resources": [{ "resource": "errand/communication", "level": "R" },
                { "resource": "errand/parameter", "level": "RW" }]
}
```

- `level` is what the caller holds the errand itself at. Reaching the endpoint at all means at least `LR`. The example
  above is the shape this takes for a caller the errand is read-only to whose grant on `errand/parameter` carries the
  write: `title` follows the errand and `parameters` follows the resource serving it.
- `fields` lists the fields the caller reaches, each named as the property is written in the errand payload rather than
  as the `ErrandField` constant, so a client looks the answer up against what it renders and adding a field here leaves
  the published contract alone. One that is not listed is absent from the errand payload, which says nothing about an endpoint of its own serving it - `resources` answers that. Fields carry **no level of
  their own** — a namespace may only hold an individual key to read, never a whole field, so a field is writable exactly
  when what serves it is: the errand for most of them, and for `parameters` and `jsonParameters` the resource carrying
  their own write endpoint, so a field's `level` may be **wider than the errand's**. Every property a response carries
  is a field, `phases` and `actions` included — the one exception is `activePhaseId`, which is inbound only: a request
  names the phase to move the errand into, and the response carries the phases themselves, of which the active one is
  the phase not yet ended. Whether a property is writable *at all* is a separate question answered by `readOnly` in the
  schema.
- A key restriction is all or nothing. `allKeys: true` means the field carries no key restriction and every key of it
  follows the field's own `level`, including keys that may be added. `allKeys: false` means `keys` is exhaustive: those are the only
  keys the caller reaches, each with its own level, already held against the level of the errand.
- A granted key is listed whether or not the errand carries it yet, so a key shown as `RW` may be **created** as well as
  changed. That is what lets a form be rendered editable before anything is saved to it.
- `allKeys` and `keys` are only set for the keyed fields `parameters`, `jsonParameters` and `externalTags`.
- `resources` covers the errand scoped resources the caller reaches, each named by the path access is granted on rather
  than by the `ProtectedResource` constant, for the same reason the fields are. The access definition above maps the two
  onto each other. The errand itself is reported as `level` rather than repeated here.

A resource grant never stands in for the labels. Every endpoint reached through labels needs both: the access mapper must grant the resource
at the level the operation asks for, *and* the caller's labels must reach the errand at the level that resource demands
of them. What the two are held against differs, though, which is why `resources` may report a level **above** `level`:
with `resourceAccessControl` on, `{errand: R, errand/parameter: RW}` and labels at read opens
`PATCH /errands/{errandId}/parameters/{key}` while leaving `PATCH /errands/{errandId}` refused, and the report says
exactly that — `level: "R"` with `errand/parameter` at `RW`.

The keys of a keyed field follow the same split, so a `parameters` key may be reported `RW` on an errand reported `R`.
Only `parameters` and `jsonParameters` are reported by the resource of their own write endpoint. `measures` has one too,
`/measures` guarded on `errand/measure`, but is reported by the errand; `externalTags` and every other field are
written through `PATCH /errands/{errandId}` alone and stay held against the errand.

One grant the response cannot express: a whole keyed collection granted *and* held to read
(`{"field": "PARAMETERS", "level": "R"}` with no keys — namespace configuration still names fields and resources by
constant, only the report uses property and path). It has no keys to carry the restriction and fields carry no level, so
it is reported as `allKeys: true` and overstates what the write paths accept. No namespace configures this.

`AccessControlSpecificationParityTest` holds the in-memory answer this endpoint reports to the JPA specification that
actually guards every endpoint, so the two cannot drift apart.

## A caller identified by a token

The caller of a request is the identifier in `X-Sent-By`, which the calling application writes. The service takes it
at its word: an application that may call the service may name anyone. That is how the case workers' own application
calls, and it decides for itself which namespaces a person is let into, from the groups of their login.

A caller can also be identified by a token of their own, issued by the organisation's identity provider for this
service. The token is verified here, against the provider's keys, and the caller is read from it. A value sent in
`X-Sent-By` is then ignored. An application that passes a person's token on names no one itself, and cannot act as
anyone but the person who is signed in to it.

### Turning it on

Nothing changes until dept44's JWT verification is configured with a verifier that names the caller (the dept44
README, "The caller, from a verified JWT"):

```yaml
dept44:
  jwt-verification:
    enabled: true
    verifiers:
      person:
        header-name: x-jwt-ad
        jwk-set-uris:
          - https://<identity-provider>/keys
        issuer: https://<identity-provider>
        audiences[0]: <the audience this service is registered as>
        required: false
        identity:
          claim: <the claim that holds the ad account>
```

`required: false` keeps the callers that send `X-Sent-By` and no token working as before. The claim has to hold the
same value those callers send as the ad account, since it is compared with `assignedUserId` and `reporterUserId` as
it is.

### What such a caller reaches

A token says who the person is and nothing about what they may do, and anyone the identity provider issues a token
for can present one. So a caller identified by a token is held to more than a caller named in `X-Sent-By`
(`TokenCallerInterceptor` and `AccessControlService`):

- **Only the operations marked `@OpenToTokenCaller`.** Every other operation answers `403`. The marked ones are:

  |                       Operation                        |                    Answers with                     |
  |--------------------------------------------------------|-----------------------------------------------------|
  | `GET /{municipalityId}/errands/mine`                   | The caller's errands, across namespaces             |
  | `GET /{municipalityId}/{namespace}/errands/{errandId}` | One errand                                          |
  | `GET /{municipalityId}/{namespace}/metadata`           | The display names of statuses, categories and types |

- **In a namespace with access control on**, the rules of the namespace decide what the caller reaches, as for any
  caller.

- **In a namespace without it**, an errand is reached only by the person it is assigned to and the person who
  reported it. To anyone else it answers `404`, as an errand that does not exist.

Before an operation is marked, make sure it holds the caller to what they may see in both kinds of namespace. That
holds for one that reads the errand through `AccessControlService`. The rule is part of the query that fetches the
errand, so an errand that is reassigned is out of reach of its former handler at once.

### The errands of the caller

`GET /{municipalityId}/errands/mine?relation={assigned|group|reported}` answers with the errands of the caller in
every namespace of the municipality, as the page of a namespace does, with `namespace` and `namespaceDisplayName`
added to each errand. It is open to any caller that is an ad account, identified by a token or not.

| `relation` |                                                Returns the errands                                                |
|------------|-------------------------------------------------------------------------------------------------------------------|
| `assigned` | assigned to the caller                                                                                            |
| `reported` | reported by the caller                                                                                            |
| `group`    | none, for now. Which groups a person belongs to is not known to the service, so no queue can be said to be theirs |

In a namespace with access control on, an errand is only returned if the caller also reaches it by the rules of that
namespace, with the fields those rules give them. Drafts and soft deleted errands are left out unless `filter` names
them, and `filter` and `sort` are those of the listing of a namespace. Without a sort the errands last touched come
first.

A `filter` or a `sort` can not be used to find out what a field holds that the caller is not shown. An errand is left
out of the answer, and of the count, when the request names a property of a field withheld from the caller on that
errand. The request is not refused, since the same property may be shown on the errands of another namespace.

## Process Integration

A namespace can have its errands driven by a case handling process running in a process engine. Like access control,
this is **opt-in per namespace** and off by default: a namespace without a process consumer publishes nothing and is
unaffected by everything below. The full design, in Swedish, is in
[`docs/alkt-processintegration.md`](docs/alkt-processintegration.md).

### Onboarding a new process

How a new line of business gets its errands driven by a process. There are two cases, and they differ in what they
cost:

|                                 Case                                 |                                     What it takes                                      | Release of SupportManagement? |
|----------------------------------------------------------------------|----------------------------------------------------------------------------------------|-------------------------------|
| A new process in a process service that is already known (`pw-alkt`) | Configuration in SupportManagement, and the process deployed in the process service    | No                            |
| A new process service                                                | Code and configuration in SupportManagement, a new API in WSO2, and the service itself | Yes                           |

Every environment needs `integration.pw-alkt.url` and the OAuth2 client `pw-alkt` (`token-uri`, `client-id` and
`client-secret`) whether or not any namespace runs a process: the service does not start without them.

#### A new process in a known process service

1. **Model and deploy the process** in the process service. Its process definition key is what SupportManagement
   calls the process key, and it is matched exactly. Follow the modelling rules in §9.2 of the
   [design document](docs/alkt-processintegration.md): a wait
   state reads the errand again when it is entered, a manual gate is a named message event (never a user task), no
   parallel branches change the errand, and the last step before every end event is a work step reporting the process
   as completed. SupportManagement does not check that a key is deployed; the process service answers `422` for one it
   does not know, and the event is then dropped with an `ERROR` entry on the errand.
2. **Connect the namespace** in its namespace config (`POST` or `PUT /{municipalityId}/{namespace}/namespace-config`):
   - `processConsumer`: `pw-alkt`;
   - `processTriggers`: at least `ERRAND` and `DECISION`, plus every other sub type the process should be woken by, such
     as `MESSAGE` or `ATTACHMENT`;
   - `accessControl`: `false`, since a process consumer cannot be combined with access control.

   See [Turning it on](#turning-it-on).

3. **Point the labels at the process.** Give the label, or labels, of the errands the process is to run the attribute
   `processKey` with the process definition key, and `processStartMode` `MANUAL` to begin with
   (`PUT /{municipalityId}/{namespace}/metadata/labels`). An errand's labels may name one process key only. See
   [Which process an errand belongs to](#which-process-an-errand-belongs-to) and [Label rules](#label-rules).

4. **Try it by hand.** Create an errand wearing the label. `GET .../errands/{errandId}/processes` answers
   `startable.status` `AVAILABLE` with the key, `POST .../processes/start` starts the process, and within seconds the
   instance shows in the list and its entries in `GET .../process-activities`. See
   [Starting a process by hand](#starting-a-process-by-hand).

5. **Switch to automatic start** by setting `processStartMode` to `AUTOMATIC`, or removing it, once the chain behaves.
   From then on every errand event that passes the triggers starts the process for an errand that has neither a live
   nor a completed process — and that includes **existing errands already wearing the label, the next time they
   change**. Switching back is the same attribute change; neither needs a release.

Whether events are getting through is visible in the health indicator `process_event_relay`, which turns unhealthy
when the oldest undelivered event is older than `scheduler.process-event.unhealthy-after`, and at once when an
undelivered event is addressed to a consumer other than `pw-alkt`, which nothing delivers.

The process life of an errand and the locks on its decisions rest on the process service reporting a process as
`COMPLETED` when it ends, and on it reconciling instances that vanish from the process engine without a report. Without
both, a process can stand as `RUNNING` for good: its decisions never lock, and the errand can never be started again.

#### A new process service

The relay delivers only to `pw-alkt`, through one Feign client. A process service of its own is therefore a release of
SupportManagement:

|                                              Step                                              |           Where            |
|------------------------------------------------------------------------------------------------|----------------------------|
| An OAuth2 client registration and provider for the service                                     | `application.yml`          |
| A Feign client with its configuration and properties, like `PwAlktClient`                      | code and `application.yml` |
| The relay delivering to the new consumer, and the validation of `processConsumer` accepting it | code                       |
| An API for the service in WSO2, which all REST traffic between the services passes             | WSO2                       |

After that the namespace is connected exactly as above, with the new consumer's name in `processConsumer`.

The process service in turn has to keep the contract `pw-alkt` keeps:

- **Take events** at `POST /{municipalityId}/{namespace}/process/errand-events` (see
  [`pw-alkt-api.yaml`](src/main/resources/integrations/pw-alkt-api.yaml)). Answer `202` when the event is taken, and
  `422` only for an event it can never take, such as an unknown process key — that event is dropped for good, while
  every other answer is retried until `scheduler.process-event.max-age`. The same event can arrive twice.
- **Start a process** only when the errand has no live instance, the event carries a `processKey` and `startAllowed`
  is `true`, with the errand id as business key. Register the start with `POST .../errands/{errandId}/processes`, a
  failed one included, and abort the new instance if the answer is `409`.
- **Wake the process** on every other event: correlate the message `errandUpdated`, or `signalName` when the sub type
  is `SIGNAL`. A correlation that finds no wait state is normal and answered `202`.
- **Delete the instance** when the event type is `DELETE`.
- **Report** the state of the instance from every work step with `PUT .../processes/{processInstanceId}`: the status,
  the current activity, the activities performed, `awaitingSignals` for the gate it waits at, and `errandVersion` for
  the version of the errand the step read. A step that changes the errand sends `If-Match` with that version. A `412`
  means the errand changed since; the step is retried against the errand as it now is. Report `COMPLETED` from the
  last step, and reconcile instances that end without a report: the process life and the decision locks rest on it.
- **Identify itself** in every call with `X-Sent-By: <consumer>; type=processEngine` and `processService` set to the
  consumer name, and send `X-Trigger-Process: false` on its writes, so that they do not wake the process again. A report
  or a registration without `X-Sent-By`, with a `processService` other than the consumer, or whose `X-Sent-By` names
  anyone else, an AD account included, is refused with `400`, as is one in a namespace without a process consumer.

### Turning it on

Two namespace config values decide it:

|       Field       |     Config key     |                                                                                                Meaning                                                                                                |
|-------------------|--------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `processConsumer` | `PROCESS_CONSUMER` | The process engine running the namespace's processes, and the address its events go to. The only one known is `pw-alkt`, and any other value is refused with `400`. Leaving it out means no processes |
| `processTriggers` | `PROCESS_TRIGGER`  | The errand event sub types worth waking the process for: any of `ATTACHMENT`, `DECISION`, `ERRAND`, `HANDOVER_IN`, `HANDOVER_OUT`, `MESSAGE` and `SUSPENSION`, each listed once                       |

A process consumer **cannot be combined with access control**. The access mapper only grants access to AD accounts, so
every read and write the process makes would be denied. A namespace config with both is refused with `400`.

A namespace with a process consumer **must list `ERRAND` and `DECISION` among its triggers**, or the config is refused
with `400`. Without `ERRAND` an errand given its process label after it was created never starts its process, and
without `DECISION` a process waiting for its decision is never told that it has been made. The commands `PROCESS` and
`SIGNAL` may never be listed: they always reach the process, and listing them would suggest otherwise. Nor may `NOTE`
and `SYSTEM`: events about notes are never published and system events are about labels, so no event of theirs ever
reaches a process. A config stored
before these rules is not checked until it is written again.

### Which process an errand belongs to

The answer is read from the errand's **own** labels, through three label attributes:

|     Attribute      |             Values              |                                                             Meaning                                                             |
|--------------------|---------------------------------|---------------------------------------------------------------------------------------------------------------------------------|
| `processKey`       | the key of a process            | Which process the errand runs                                                                                                   |
| `processStartMode` | `AUTOMATIC` (default), `MANUAL` | Whether SupportManagement starts the process itself. Read from the labels that gave the key, where `MANUAL` on any of them wins |
| `processBlocked`   | `true`, `false`                 | `true` keeps every process away from the errand, see [Blocking processes](#blocking-processes-for-an-errand)                    |

The label tree is not walked, so the answer stays the same as long as the errand wears the same labels. Renaming a
label leaves it alone, while moving one gives the errands wearing it new ancestors, which the label rules below hold
like any other change. Deprecated labels are not read for the key, but a deprecated label with `processBlocked` set
to `true` still blocks.

A label write (`POST` or `PUT` of `/metadata/labels`) is refused with `400` when `processStartMode` is anything but
exactly `AUTOMATIC` or `MANUAL`, when it stands on a label without `processKey`, when `processBlocked` is anything but
exactly `true` or `false`, when an attribute key is spelled like `processKey`, `processStartMode` or `processBlocked`
in any other way (another case, surrounding blanks), or when `processKey` is longer than 128 characters.
`processBlocked` may stand on a label without `processKey`.

| The labels resolve to |                          Result                          |
|-----------------------|----------------------------------------------------------|
| Exactly one key       | That process                                             |
| No key                | No process. Not an error                                 |
| Two or more keys      | No automatic start, and an `ERROR` entry naming the keys |

SupportManagement does not check that a key names a process that is actually deployed — only the process engine knows,
and it answers `422` for one it does not recognise.

### Label rules

Labels can silently stop answering which process an errand belongs to: two labels naming two processes resolve to
neither, and a key exchanged for another leaves the running process with nothing to wake it. Neither fails anywhere —
the errand just stops moving. Two rules therefore hold whenever labels are written:

1. **An errand's labels may name at most one `processKey`.** This holds for every errand, with or without a process.
2. **Once an errand has a process — live, completed or failed — or a start of one on its way, a label change may not move it
   to another.** The keys the labels resolve to after the change must be the keys they resolved to before, so taking
   every key away is refused as well. A change that leaves them naming the process the errand actually runs, or is
   being started with, is always allowed, which is the way back for an errand whose label has lost its key.

Only the key is held still: `processStartMode` may be changed freely, even on an errand with a process.

|                                                  Writer                                                  |  Rules  |                                   When refused                                    |
|----------------------------------------------------------------------------------------------------------|---------|-----------------------------------------------------------------------------------|
| `POST /errands` (also handover and e-mail intake)                                                        | 1       | `400` — a new errand has no process yet                                           |
| `PATCH /errands/{errandId}`                                                                              | 1 and 2 | `400`                                                                             |
| The `ADD_LABEL` action                                                                                   | 1 and 2 | The labels are not added, and an `ERROR` entry is written on the errand           |
| Labels moved or merged in the metadata (a MOVE or MERGE step of a restructure, `LabelRestructureRunner`) | 1 and 2 | The errand keeps the labels it had, and an `ERROR` entry is written on the errand |

A scheduled action, or a label move or merge, that goes through is recorded as a revision and an errand event without a
notification, and reaches the process like any other change.

The rules are checked against the labels the errand would actually wear, including the ancestors added to them.

An errand can still end up naming two processes if `processKey` is added to a label the errand already wears, since no
write to the errand happens. Such an errand gets `400` on every label change until the label naming a process other
than the one it runs is removed — which is always allowed, as it resolves the errand to that process. An errand without
a process may drop either label.

### Blocking processes for an errand

An errand wearing a label with `processBlocked` set to `true` is kept away from every process. Labels are stored
together with their ancestors, so a block on a parent label holds for every errand wearing a label under it.

- **Nothing about the errand reaches a process.** No outbox row is written for any event of the errand — a creation,
  a change, an attachment, a decision, a message, a start, a signal or a deletion — whoever writes it, whatever
  `X-Trigger-Process` says, and whatever other labels the errand wears. The event itself is written to the event log as
  usual. The block is asked after the draft, `X-Trigger-Process` and the triggers, and before the emergency brake, so a
  blocked errand never trips the brake. Commands and deletions skip the header and the triggers, so for them the block
  comes right after the draft.
- `startable.status` is `PROCESS_BLOCKED`, and `POST .../processes/start` and `POST .../processes/{id}/signals` answer
  `409`.
- **An AD account cannot take the label off.** A change to the labels made by an AD account that takes off a label
  carrying `processBlocked=true`, even while another such label stays, is refused with `409`, and nothing of the change
  is written. A
  service identity may take the label off. Adding the label is open to both.
- A label move, merge or restructure carries the identity of the one who asked for it. Asked for by an AD account, it
  leaves an errand whose blocking label it would take off with the labels it had, and writes an `ERROR` entry
  `LABEL_REMOVES_PROCESS_BLOCK` on it. Asked for by a service identity, the label is taken off.
- Once the label is off, the next event of the errand reaches the process as usual. The events held back while the
  errand was blocked are not sent afterwards.

### How events reach the process

- Every errand event that matches the triggers becomes a row in an outbox, **in the same transaction** as the change.
  If the row cannot be written, the change is rolled back and the cause is logged as an error. Events about notes are
  never published.
- A relay delivers the rows: right after the commit, for the rows of that errand, and on the schedule in
  `scheduler.process-event` for whatever the direct run did not reach.
- Rows are delivered per errand, oldest first. The first row that does not go through ends the delivery for its errand:
  the rows before it are acknowledged, and it and the later rows of the errand are tried again on the next run. The
  scheduled run then goes on with the rows of other errands, counting for an errand that failed the rows it tried, the
  failing one included, against `batch-size`, so an errand that never gets through holds back no other. An open circuit
  breaker of `pw-alkt` ends the run.
- `422` from the process engine is permanent — the row is consumed and an `ERROR` entry `PROCESS_KEY_NOT_DEPLOYED` is
  written on the errand, at most once per `window`, on its live instance if it has one, and none for a deletion. The
  status of an instance is left to the reports of its process. Anything else is retried until the row passes
  `scheduler.process-event.max-age`.
- The process engine sets `X-Trigger-Process: false` on its own writes, so that they do not wake it again. The header is
  **ignored for AD accounts**, so a handler's change always reaches the process.
- An emergency brake stops publishing for an errand once `process-engine.loop-guard.max-events-per-errand` events (50
  by default) written within `window` (10 minutes) have been delivered to its process. Further events are dropped and
  an `ERROR` entry `EVENT_RATE_EXCEEDED` is written. Only delivered events are counted, so a delivery outage never trips
  it.
- A deletion passes the trigger filter, the header and the brake alike, though not a block (see above): it cannot loop, and holding it back would leave
  the process running for an errand that no longer exists.
- So does a command, a handler's start or signal: it is a person pressing a button rather than something that
  happened to the errand.
- Every event carries `startAllowed`, which says whether the process engine may start a process for it. It is set for
  a start command, and otherwise only when the errand has no live and no completed process, no start of another
  process is on its way, and no label naming the key of the event has `processStartMode` `MANUAL`.
- A decision concluded by an AD account passes the brake, and nothing else. It is the event a waiting process needs,
  and a person is no loop. A decision the process concludes itself is held to the brake like any other write of the
  process.
- The retention purge tells the process of every errand it removes, except a draft or one wearing a blocking label,
  with a `DELETE` event that writes nothing to the event log and notifies no one.
- `X-Notify: false` silences notifications only. The event reaches the process all the same.
- The relay and the nightly cleanup are configured under `scheduler.process-event` and `scheduler.process-cleanup`. The
  settings of their own, and their defaults, are documented in `ProcessEventRelayProperties` and
  `ProcessEventCleanupProperties`. The direct run is configured under `process-engine.direct-run`, documented in
  `ProcessEngineProperties`; a direct run arriving at a full pool is dropped and left to the schedule.
- The namespace config is cached per pod for ten minutes, and a change to it evicts the cache only in the pod that took
  it. A changed `processConsumer` or trigger list can therefore take up to ten minutes to hold in every pod.

### Endpoints

All under `/{municipalityId}/{namespace}/errands/{errandId}`:

| Method |                   Path                   |                                       Purpose                                        |
|--------|------------------------------------------|--------------------------------------------------------------------------------------|
| `PUT`  | `/processes/{processInstanceId}`         | The process engine reports the state of an instance                                  |
| `POST` | `/processes`                             | The process engine registers a start, including one that failed                      |
| `GET`  | `/processes`                             | Every process the errand has had, newest first, and whether a new one may be started |
| `POST` | `/processes/start`                       | A handler starts the handling of the errand                                          |
| `POST` | `/processes/{processInstanceId}/signals` | A handler steps the process past the gate it waits at                                |
| `GET`  | `/process-activities`                    | The activity log of the errand, optionally narrowed to one instance                  |

The errand itself carries its process in `errand.process`: the live one, or the latest when none lives. A namespace
without a process consumer reads no process at all.

A report on an instance that has already run to its end (`COMPLETED`) that says anything else, or on a `FAILED`
instance that says anything but `FAILED` once another instance of the errand has completed, is answered `200` with the
instance as it stands: the activities it carries are stored, and nothing else changes. A report that would make an
instance live or completed while another instance of the errand lives is `409`; a `FAILED` report is taken beside it.
A new instance on an errand whose process has completed, or with another key than its instances, is `409`.

### Starting a process by hand

`GET .../processes` answers with `startable` beside the list, which is what a start button is lit, dimmed and
explained by:

| `startable.status`  |                                    Meaning                                    |
|---------------------|-------------------------------------------------------------------------------|
| `AVAILABLE`         | A process may be started now, with one of the keys in `processKeys`           |
| `LIVE_INSTANCE`     | A process is already running for the errand                                   |
| `PROCESS_COMPLETED` | A process has run to its end. A new process means a new errand                |
| `START_PENDING`     | A start is on its way to the process engine and not yet delivered             |
| `NO_PROCESS_KEY`    | No label of the errand names a process the errand can be started with         |
| `NO_PROCESS_ENGINE` | The namespace runs no processes                                               |
| `PROCESS_BLOCKED`   | A label of the errand carries `processBlocked=true`                           |
| `ERRAND_DRAFT`      | The errand is a draft. A process is started only once it has been made active |

`processKeys` is empty whenever the status is not `AVAILABLE`, and holds two or more keys when the labels point at
different processes. Once an errand has had a process, a start that failed included, only the key of that process is
offered, and a key longer than 128 characters is never offered. The start mode of the labels does not affect the
answer.

A handler starts the process with `POST .../processes/start`, and `{ "processKey": "<key>" }` when more than one key is
offered — the body may be left out otherwise, and a blank key counts as none:

| Code  |                                                                                  When                                                                                  |
|-------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `202` | The start is recorded and handed on to the process                                                                                                                     |
| `400` | No label names a process to start, several do and the request names none, the key is not among those offered, or the namespace runs no processes                       |
| `403` | The caller is not an AD account                                                                                                                                        |
| `404` | The errand does not exist in the namespace                                                                                                                             |
| `409` | The errand is a draft, has a live process, its process has run to its end, a start of another process is already on its way, or a label of the errand blocks processes |

- An accepted start writes an entry of type `START` to the activity log, naming the sender and belonging to no process
  instance, and an errand event with the sub type `PROCESS` carrying the chosen key and `startAllowed`. It changes
  nothing on the errand and **sends no notification**.
- The command works in both start modes. In `AUTOMATIC` mode it is the way a start that failed is tried again.
- A start pressed while one with the same key is still undelivered — sent by hand, or an automatic start — is answered
  `202` and recorded like any other, with its entry and its event, but hands the process no second start.
- The process shows in `GET .../processes` once the process engine has registered it. While the start is undelivered
  `startable` says `START_PENDING`, and the user interface should show the start as on its way. Between delivery and
  registration it says `AVAILABLE` again for a moment; a second start in that gap is turned away by the process
  engine and by the `409` of the registration.

### Stepping a process by hand

Whether a step waits for a person is decided in the process model, not in SupportManagement. A gate that waits for a
named message is a manual one, and the process engine reports the names it waits for in `awaitingSignals` of its
report — a name and a display label each. SupportManagement stores them without interpreting them, replaces them as a
whole with every report, and shows them on `errand.process`. An empty list means the process waits for no person, and
a process that has run to its end (`COMPLETED`) always waits for no one. A `FAILED` process keeps, and still takes, the
signals it last reported.

A handler answers with `POST .../processes/{processInstanceId}/signals` and `{ "signal": "<name>" }`:

| Code  |                                                                               When                                                                                |
|-------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `202` | The signal is recorded and handed on to the process                                                                                                               |
| `400` | `signal` is missing, blank or longer than 128 characters, or the namespace has no process consumer                                                                |
| `403` | The caller is not an AD account                                                                                                                                   |
| `404` | The errand does not exist, or has no such process instance                                                                                                        |
| `409` | The process does not wait for the signal right now, or has run to its end (`COMPLETED`) — read the errand again. Also when a label of the errand blocks processes |

- The name has to match one of `awaitingSignals` **exactly**, case included, since that is what the process engine
  correlates on. Names are stored and compared exactly too, so names differing only in case are two signals. A button
  pressed after the process has reported that it moved on is a `409`, not a second step.
- **Sending a signal consumes nothing.** Until the process reports where it went, the same signal is accepted again: a
  double click writes two entries and two events, and the process engine correlates the first and ignores the second.
  The user interface should therefore not offer a button again once it has been pressed, until the errand is read anew.
- An accepted signal writes an entry of type `SIGNAL` to the activity log, naming the sender, and an errand event with
  the sub type `SIGNAL`, which carries the name to the process in `signalName`. It changes nothing on the errand,
  moves no version and **sends no notification**.
- Only AD accounts may send one: the entry it leaves has to say which person stepped the process on, and a service
  name answers nothing. Publication does not depend on the check — commands pass the loop guard of their own accord.
- The signal carries a name and nothing else. A reason for the step belongs in a note on the errand, which is kept as
  long as the errand, while the activity log is swept after a year.

### The decision

The decision is the ordinary `/decisions` resource of the errand, the same for errands with and without a process. What
a process adds:

- **Creating, changing and deleting a decision** is logged as an errand event with the sub type `DECISION`, notifies
  the handler and the subscribers, and moves the version of the errand, so that a work step holding an older `ETag`
  gets `412`. This holds in every namespace, with or without a process; only the publication to the process needs a
  process consumer. Its terms, attachment links and JSON parameters do none of it.
- **Who may claim which method:** `MANUAL` is written by an AD account, and `AUTOMATIC` by a caller that is not one. In
  a namespace with a process consumer, `AUTOMATIC` is written only by that consumer, recognised by the value of
  `X-Sent-By`. Anything else is `403`. The process row that made an automatic
  decision is set by SupportManagement in `errandProcessId`, and is never taken from the request.
- **When a decision is locked**, and only on an errand that has a process:
  - once the process has run to its end (`COMPLETED`), no decision of the errand can be created, changed or deleted;
  - once a decision is `COMPLETED`, it can no longer be changed or deleted, nor can its terms or attachment links;
  - an attachment of the errand linked to a locked decision cannot be deleted, nor can an investigation a locked
    decision rests on.

  Every one of these is answered with `409`. The errand itself is not locked: `DELETE /errands/{errandId}` removes it
  with its decisions, locked or not, as do the retention purge and the deletion of soft deleted errands, and a soft
  delete keeps the decisions with the errand. The JSON parameters of a decision are never locked, since legal force and
  service of the decision are known only after it is made. An errand without a process is never locked. A decision
  that has to be corrected once it is locked is corrected in a new errand, referred from the first.

- **The justification** nearly always holds personal data, and is masked in the payload log (`logbook.body-filters`).

## Contributing

Contributions are welcome! Please
see [CONTRIBUTING.md](https://github.com/Sundsvallskommun/.github/blob/main/.github/CONTRIBUTING.md) for guidelines.

## License

This project is licensed under the [MIT License](LICENSE).

## Code status

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=Sundsvallskommun_api-service-support-management&metric=alert_status)](https://sonarcloud.io/summary/overall?id=Sundsvallskommun_api-service-support-management)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=Sundsvallskommun_api-service-support-management&metric=reliability_rating)](https://sonarcloud.io/summary/overall?id=Sundsvallskommun_api-service-support-management)
[![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=Sundsvallskommun_api-service-support-management&metric=security_rating)](https://sonarcloud.io/summary/overall?id=Sundsvallskommun_api-service-support-management)
[![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=Sundsvallskommun_api-service-support-management&metric=sqale_rating)](https://sonarcloud.io/summary/overall?id=Sundsvallskommun_api-service-support-management)
[![Vulnerabilities](https://sonarcloud.io/api/project_badges/measure?project=Sundsvallskommun_api-service-support-management&metric=vulnerabilities)](https://sonarcloud.io/summary/overall?id=Sundsvallskommun_api-service-support-management)
[![Bugs](https://sonarcloud.io/api/project_badges/measure?project=Sundsvallskommun_api-service-support-management&metric=bugs)](https://sonarcloud.io/summary/overall?id=Sundsvallskommun_api-service-support-management)

---

Copyright (c) 2026 Sundsvalls kommun
