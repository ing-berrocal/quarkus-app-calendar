# quarkus-app-calendar

This project uses Quarkus, the Supersonic Subatomic Java Framework.

## Company administration

`GET /api/empresa` lists companies and `GET /api/empresa/{id}` retrieves one.
`POST /api/empresa` creates a company and `PUT /api/empresa/{id}` updates it.
Both write operations require `tenant`, `nit`, `razonSocial`, and
`correoElectronico`. The tenant is unique, at most 10 characters, and cannot
be changed after creation; duplicate or changed tenant values return HTTP 409.
The server assigns `fechaRegistro` at creation and preserves it on updates.
Missing companies return HTTP 404. These endpoints do not filter by tenant or
manage tenant-user memberships.

## Tenant user administration

`GET /api/tenant-users` lists tenant memberships, and
`GET /api/tenant-users/{tenant}` lists memberships for one tenant.
`GET /api/tenant-users/users/me/tenants` lists the companies for the user identified
by the `sub` claim of a verified Bearer JWT. Each result contains `tenant` and
`razonSocial`. It uses the `public.company_tenant` view defined in `infra/init.sql`;
create that view in existing databases before deploying this change. Invalid, missing, or subjectless
tokens return HTTP 401. Configure `mp.jwt.verify.issuer`,
`mp.jwt.verify.audiences`, and `mp.jwt.verify.publickey.location` for token verification.
`GET /api/tenant-users/{tenant}/{userId}` retrieves a membership.
`POST /api/tenant-users` creates a membership; the tenant must exist and the
`tenant`/`userId` pair must be unique. `PUT /api/tenant-users/{tenant}/{userId}`
updates a membership's email, and `DELETE /api/tenant-users/{tenant}/{userId}`
removes it. Request bodies require `tenant`, `userId`, and a valid `email`.

## Appointment status

Appointment creation (`POST /api/appointment/add` and `/add-with-time-range`)
and editing (`PUT /api/appointment/edit/{id}`) accept nullable `serviceId` and
`employeeId` instead of `serviceInstanceId`. Each supplied ID must exist, but
the employee need not be assigned to that service. `requestTimeEnd` is required
without a service; otherwise it defaults to the service duration. An appointment
without an employee blocks all instances of its service at its start time. An
assigned employee is unavailable at that time across services. Calendar and
appointment responses include `serviceId` and `employeeId`. Instances sharing
the same employee can no longer be distinguished by an appointment and are
therefore all treated as occupied for that employee.

Before deploying against an existing PostgreSQL database, run
`infra/migrate-appointment-service-employee.sql` once. It copies service and
employee IDs from the existing instances, fails on missing references, and
recreates the calendar view. The original instance identity is not retained.

New appointments are saved as `CREATED`. `PUT /appointment/edit-status` accepts
`appointmentId`, a required `status`, and a required `note`. Status can be an
enum name or its Spanish description: `CREATED`/`Creada`,
`CONFIRMED`/`Confirmada`, `CANCELLED`/`Cancelada`, `NO_SHOW`/`No presentado`,
or `ATTENDED`/`Atendida`. Changes to the same status are rejected; successful
changes are recorded in the status history.

Appointment responses include `status` as the Spanish description. Calendar
responses retain `confirmed`, which is true for `CREATED` and `CONFIRMED`.
Those two statuses count as active for customer and schedule queries. Exact
availability checks continue to consider appointments in every status.
The database is expected to contain enum names; legacy `A`/`C` values are not
converted by the application.

## Tenant-scoped appointments and customers

Appointment create/edit/status request bodies accept an optional `tenant` code.
Appointment calendar endpoints accept `tenant` as a query parameter. Customer
create/update and lookup/search request bodies accept the same code; customer
list and by-ID endpoints accept it as a query parameter. The code is nullable,
limited to 10 characters, and references `public.empresa.tenant`. Supplying it
filters reads to that tenant; omitting it preserves the existing unfiltered
behavior. This is a data filter, not authorization.

Tenant path forms are available alongside the existing query/body forms.
Appointments use `/api/appointment/{tenant}` and
`/api/appointment/{tenant}/schedule`, `/add`, `/add-with-time-range`,
`/edit/{id}`, and `/edit-status`. Customers use
`/api/customer/{tenant}` for list/create/update and
`/api/customer/{tenant}/by-document`, `/search`, and `/by-id/{id}` for lookups.
The schedule endpoints use `/api/schedule/{tenant}`, with `/instance` and
`/instance-by` subpaths. When using these routes, the path tenant is used for
the operation and overrides any tenant value in the request body.

Before deploying to an existing database, run
`infra/migrate-tenant-appointment-tercero.sql` once. It adds nullable tenant
columns to `appointment` and `tercero`, creates their company foreign keys, and
recreates `view_appointment` with the appointment tenant.

## Appointment statistics

`GET /api/statics/appoinment` returns monthly counts of appointments by their
scheduled date and current status. `CONFIRMED` counts as `confirmed` and
`CREATED` as `pending`; other statuses are excluded.
Tenant-scoped forms are `/api/statics/appoinment/{tenant}` and
`/api/statics/appoinment/{tenant}/daily`; their counts include only appointments
for that tenant. The unscoped endpoints remain available for compatibility.

Provide either `month` (1-12, in the server's current year) or both `startDate`
and `endDate` in `YYYY-MM-DD` format. Range endpoints are inclusive; results are
ordered by year and month, including months with zero counts. Partial months
include only dates within the range. Invalid, missing, or combined filters
return HTTP 400.

For example, `GET /api/statics/appoinment?startDate=2026-01-15&endDate=2026-02-28`
can return:

```json
[
  {"year": 2026, "month": 1, "confirmed": 2, "pending": 1},
  {"year": 2026, "month": 2, "confirmed": 0, "pending": 0}
]
```

For a whole month, use `GET /api/statics/appoinment?month=1`.

`GET /api/statics/appoinment/daily?month=2&year=2024` returns a count of
active (`CREATED` and `CONFIRMED`) appointments for every day of the selected
month, ordered by day and including zero counts. `month` is required (1-12);
`year` is optional (1-9999) and defaults to the server's current year. Invalid
or missing parameters return HTTP 400. For example, the response begins:

```json
[
  {"day": 1, "count": 2},
  {"day": 2, "count": 0}
]
```

The optional `AppointmentStatisticsPostgresTest` requires a disposable
PostgreSQL database: set `APPOINTMENT_STATISTICS_DB_URL` to its JDBC URL and use
the test-only username and password `statistics_test`. **The test drops and
recreates the schema**; never point it at a database containing useful data.

## Tenant-scoped employees

Employee endpoints use `/api/employee/{tenantId}`: `GET` lists employees,
`POST` creates an employee, and `PUT /{id}` updates an employee's name. Creation
requires an existing tenant, and updates to employees belonging to another
tenant return 404. Employees with a null tenant must be assigned to a tenant
before they can be managed through these endpoints. The tenant path filters
data but does not authorize the caller.

## Tenant-scoped services

Service endpoints use `/api/service/{tenantId}`. The tenant must exist
when creating a service; reads and changes are restricted to services belonging
to that tenant. Service instances can only be assigned to employees belonging
to the same tenant. Existing services or employees with a null tenant must be
assigned to a tenant before they can be managed through these endpoints.
The tenant path is a data filter, not authorization: callers must separately be
authorized to access the selected tenant.

## Service instance state

Service instances use `ACTIVE`, `INACTIVE`, or `ALLOW` as their state. The
`PUT /api/service/{tenantId}/instance/{id}` request accepts these enum names case-insensitively:

```json
{
  "employeeId": 7,
  "state": "ALLOW"
}
```

Create and delete instances with:

- `POST /api/service/{tenantId}/instance` with `serviceId`, `employeeId`, and `state` in the JSON body
- `DELETE /api/service/{tenantId}/instance/{id}`

The request body also accepts `"serviceId"` for the query/body form.

Responses expose the enum name as `status`. Existing PostgreSQL installations
with a boolean `service_instance.state` column can migrate it with:

```sql
alter table public.service_instance
    alter column state type varchar(10)
    using case when state then 'ACTIVE' else 'INACTIVE' end;
alter table public.service_instance alter column state set default 'ACTIVE';
alter table public.service_instance add constraint CK_SERVICE_INSTANCE_STATE
    check (state in ('ACTIVE', 'INACTIVE', 'ALLOW'));
```

Availability rules are managed at `/api/service/{tenantId}/{serviceId}/availability-rules`:
`GET` lists rules, `POST` creates one, `PUT /{ruleId}` replaces one, and
`DELETE /{ruleId}` removes one. A rule applies to one date or repeats weekly.
For example, block a one-off time range with:

```json
{
  "recurrenceType": "DATE",
  "date": "2026-12-25",
  "startTime": "13:00",
  "endTime": "14:30"
}
```

Use `"recurrenceType": "WEEKLY"` with `"dayOfWeek": "MONDAY"` for a weekly
rule. Omit both `startTime` and `endTime` to block the full day. Time ranges
must include both values and the start must be earlier than the end.

Global rules apply to every service and use `/availability-rules/global` with
the same `GET`, `POST`, `PUT /{ruleId}`, and `DELETE /{ruleId}` operations. A
global rule is exclusive for its applicability day: creation or update returns
HTTP 409 if any global or service rule already applies, and service rules cannot
be added for a day covered by a global rule. Weekly global rules reserve every
occurrence of that weekday, including date-specific rules falling on it.

Tenant-specific global rules use `/api/availability-rules/global/{tenant}` with
`GET`, `POST`, `PUT /{ruleId}`, and `DELETE /{ruleId}`. They apply only to
services in that tenant, while existing global rules with no tenant remain
shared across tenants. Before deploying to an existing database, run
`infra/migrate-tenant-global-availability-rules.sql` once to add the nullable
tenant column and its company foreign key.

The schedule returns blocked slots with `count: 0`; overlapping service rules
are combined. Rules do not cancel or change appointments already created, but
availability checks prevent new or updated appointments from using blocked
times.

If you want to learn more about Quarkus, please visit its website: <https://quarkus.io/>.


## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./mvnw quarkus:dev
```

> **_NOTE:_**  Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

## Packaging and running the application

The application can be packaged using:

```shell script
./mvnw package
```

It produces the `quarkus-run.jar` file in the `target/quarkus-app/` directory.
Be aware that it’s not an _über-jar_ as the dependencies are copied into the `target/quarkus-app/lib/` directory.

The application is now runnable using `java -jar target/quarkus-app/quarkus-run.jar`.

If you want to build an _über-jar_, execute the following command:

```shell script
./mvnw package -Dquarkus.package.jar.type=uber-jar
```

The application, packaged as an _über-jar_, is now runnable using `java -jar target/*-runner.jar`.

## Creating a native executable

You can create a native executable using:

```shell script
./mvnw package -Dnative
```

Or, if you don't have GraalVM installed, you can run the native executable build in a container using:

```shell script
./mvnw package -Dnative -Dquarkus.native.container-build=true

podman build -f src\main\docker\Dockerfile.jvm . --tag docker.io/dberrocal/document-back:v0.1 
```

You can then execute your native executable with: `./target/quarkus-app-calendar-1.0.0-SNAPSHOT-runner`

If you want to learn more about building native executables, please consult <https://quarkus.io/guides/maven-tooling>.

## Related Guides

- REST ([guide](https://quarkus.io/guides/rest)): A Jakarta REST implementation utilizing build time processing and Vert.x. This extension is not compatible with the quarkus-resteasy extension, or any of the extensions that depend on it.
- Hibernate ORM ([guide](https://quarkus.io/guides/hibernate-orm)): Define your persistent model with Hibernate ORM and Jakarta Persistence
- Hibernate Validator ([guide](https://quarkus.io/guides/validation)): Validate object properties (field, getter) and method parameters for your beans (REST, CDI, Jakarta Persistence)
- Hibernate ORM with Panache ([guide](https://quarkus.io/guides/hibernate-orm-panache)): Simplify your persistence code for Hibernate ORM via the active record or the repository pattern
- Java Flight Recorder (JFR) ([guide](https://quarkus.io/guides/jfr)): Monitor your applications with Java Flight Recorder
- JDBC Driver - PostgreSQL ([guide](https://quarkus.io/guides/datasource)): Connect to the PostgreSQL database via JDBC

## Provided Code

### Hibernate ORM

Create your first JPA entity

[Related guide section...](https://quarkus.io/guides/hibernate-orm)

[Related Hibernate with Panache section...](https://quarkus.io/guides/hibernate-orm-panache)


### REST

Easily start your REST Web Services

[Related guide section...](https://quarkus.io/guides/getting-started-reactive#reactive-jax-rs-resources)


## Genera unas intrucciones para copoilot, que ayuden a entender el proyecto y a generar codigo util para el proyecto
### Proyecto: Quarkus-Calendar
### Descripcion: Proyecto para gestionar eventos en un calendario usando Quarkus
### Objetivo: Facilitar la gestion de eventos y recordatorios en un calendario personal o compartido
### Funcionalidades Principales: Crear, editar, eliminar y visualizar eventos en un calendario
### Tecnologias: Quarkus, Java, REST API, JPA, Hibernate, PostgreSQL
### Dependencias Clave: Quarkus Extensions (RESTEasy, Hibernate ORM, JDBC Drivers), JUnit, Mockito
### Estructura del Codigo:
- src/main/java: Codigo fuente principal
- src/main/resources: Recursos y configuraciones
- src/test/java: Pruebas unitarias e integracion
- pom.xml: Archivo de gestion de dependencias y build
### Buenas Practicas: 
- Seguir principios SOLID
- Escribir codigo limpio y mantenible
- Documentar funciones y clases
- Nombres de las clses, funciones y comentarios en ingles
- Usar control de versiones (Git)

## Naming Conventions
- Use PascalCase for class names, interfaces and enums
- Use camelCase for variables, functions, and methods
- Use ALL_CAPS for constants

## Code Quality
- Use meaningful variable and function names that clearly describe their purpose
- Include helpful comments for complex logic
- Add error handling for user inputs and API calls

### Estilo de Codigo: Seguir convenciones de nomenclatura de Java, usar espacios en lugar de tabulaciones, mantener lineas de codigo cortas
