# Banking Microservices Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Two Spring Boot microservices (customers / accounts+movements) that talk asynchronously over RabbitMQ, deliver F1–F7 of the technical test, and run with one `docker compose up`.

**Architecture:** Monorepo with a Maven aggregator and two independent services. Each service is hexagonal: `domain` (pure Java model, domain exceptions, output ports), `application` (use-case services, commands), `infrastructure` (JPA adapters, REST controllers, RabbitMQ adapters). `customer-service` publishes customer events after commit; `account-service` consumes them into a local `customer_snapshot` read model, so account operations never call customer-service synchronously.

**Tech Stack:** Java 21, Spring Boot 3.5.x (web, data-jpa, validation, amqp, actuator), spring-security-crypto (BCrypt only), PostgreSQL 16, RabbitMQ 3.13, Lombok NOT used, JUnit 5 + Mockito + AssertJ, Testcontainers (`spring-boot-testcontainers`, postgresql, rabbitmq), Awaitility, Karate `com.intuit.karate:karate-junit5:1.4.1`, Maven, Docker Compose.

**Spec:** `docs/superpowers/specs/2026-12-11-banking-microservices-requirements.md`

## Global Constraints

- Endpoint paths are exactly `/api/clientes`, `/api/cuentas`, `/api/movimientos`, `/api/reportes`.
- API surface is Spanish (paths, JSON fields, error messages) because the spec fixes Spanish names; Java identifiers, comments and commit messages are English. README is Spanish.
- Insufficient balance error message is exactly `Saldo no disponible`, HTTP 422, body is RFC 7807 `ProblemDetail` with `detail = "Saldo no disponible"`.
- All errors are returned as `ProblemDetail` (`application/problem+json`); validation errors add an `errors` map `{field: message}`. No stack traces in responses.
- Money is `BigDecimal`, DB `NUMERIC(15,2)`. Never `double`.
- Passwords stored as BCrypt hash; password never appears in any response.
- Ports: customer-service `8081`, account-service `8082`, Postgres `5432`, RabbitMQ `5672` / management `15672`.
- Databases: `customer_db`, `account_db` on one Postgres instance; user/password `bank`/`bank` (overridable via env).
- Schema is owned by `BaseDatos.sql`; services run with `spring.jpa.hibernate.ddl-auto=validate`. Tests use profile `test` (`application-test.yml`) with `ddl-auto=create-drop`. Never put an `application.yml` in `src/test/resources` (it would shadow the main one).
- RabbitMQ contract (duplicated in both services, no shared library): topic exchange `customer.events`; routing keys `customer.created`, `customer.updated`, `customer.deleted`; queue `account-service.customer-events` bound with `customer.*`; DLX `customer.events.dlx`, DLQ `account-service.customer-events.dlq`. Payload JSON: `{"type":"CREATED|UPDATED|DELETED","customerId":1,"clientId":"jlema","name":"Jose Lema","active":true,"occurredAt":"2026-12-11T10:00:00Z"}`.
- Cross-service reference is the business key `clientId` (String), never the customer DB id.
- `mvn test` from the repo root runs unit, integration and Karate tests; Docker must be running (Testcontainers). Docker image builds use `-DskipTests`.
- Commits: conventional commits, no AI attribution / no `Co-Authored-By`.

## Decisions the implementer must not re-open

- Movement type is derived from the sign: `valor > 0` → `Deposito`, `valor < 0` → `Retiro`, `valor == 0` → 400.
- Resulting balance may be exactly 0 (use case 496825: 540 − 540 = 0); only `< 0` raises `Saldo no disponible`.
- Movement date is server time (`Clock`), not client input.
- Movement update (`PUT /api/movimientos/{id}`, body `{valor}`) is allowed only on the account's latest movement; it recomputes balance from `balanceBefore`. Otherwise 409. No PATCH/DELETE for movements (CRU only).
- Account: `numeroCuenta`, `saldoInicial`, `clienteId` immutable after creation; PUT/PATCH change only `tipoCuenta` and `estado`. No DELETE (CRU only).
- Customer: `clienteId` and `identificacion` immutable after creation.
- Registering a movement locks the account row (`PESSIMISTIC_WRITE`) for the transaction.
- Customer events are published `AFTER_COMMIT` (Spring `@TransactionalEventListener`); transactional outbox is documented in README as the next step, not implemented.
- Account creation requires an existing, active customer in the local snapshot (404 `Cliente no encontrado` / 422 `Cliente inactivo`).
- Customer `DELETED` event marks the snapshot inactive and deactivates all that customer's accounts.
- Report statement line "Saldo Inicial" = balance before that movement (`saldo - valor`); "Saldo Disponible" = balance after it. Lines ordered by date descending. Date format `d/M/yyyy`.
- Report query: `GET /api/reportes?fecha=2022-02-01,2022-02-10&cliente=mmontalvo` (ISO dates, comma-separated, inclusive, end date covers the whole day).

## Review Focus

1. **Two concurrent withdrawals on the same account** — a user expects no lost update: balance 1000, two simultaneous −600 → exactly one 201 and one 422, final balance 400. Test in Task 10.
2. **Account created for a customer whose event has not arrived / does not exist** — expect 404 `Cliente no encontrado`, not 500. Test in Task 7.
3. **Withdrawal that leaves exactly 0, and a zero-value movement** — 0 balance is accepted; `valor = 0` is 400. Test in Task 5.
4. **Duplicated or out-of-order customer events** (RabbitMQ redelivery) — expect idempotent upsert; an event older than the snapshot's `updatedAt` is ignored; `DELETED` for an unknown client does not throw. Test in Task 6.
5. **Report with malformed or inverted range, or a customer with no movements** — malformed/inverted → 400; no movements → 200 with empty `movimientos`; movements on the end date are included. Test in Task 9.

---

## File Structure

```
pom.xml                                  # aggregator: modules customer-service, account-service
.gitignore
BaseDatos.sql
docker-compose.yml
README.md
postman/banking-microservices.postman_collection.json

customer-service/
  pom.xml  Dockerfile
  src/main/java/com/bank/customer/
    CustomerServiceApplication.java
    domain/model/        Person.java, Customer.java, Gender.java
    domain/event/        CustomerEvent.java, CustomerEventType.java
    domain/exception/    DomainValidationException.java, CustomerNotFoundException.java, DuplicateCustomerException.java
    domain/port/         CustomerRepository.java, PasswordHasher.java, CustomerEventPublisher.java
    application/         CustomerService.java
    application/command/ CreateCustomerCommand.java, UpdateCustomerCommand.java, PatchCustomerCommand.java
    infrastructure/persistence/ PersonEntity.java, CustomerEntity.java, CustomerJpaRepository.java, CustomerPersistenceAdapter.java, CustomerEntityMapper.java
    infrastructure/security/    BCryptPasswordHasher.java
    infrastructure/messaging/   RabbitConfig.java, SpringCustomerEventPublisher.java, CustomerEventRabbitRelay.java
    infrastructure/web/         CustomerController.java, GlobalExceptionHandler.java
    infrastructure/web/dto/     CustomerRequest.java, CustomerUpdateRequest.java, CustomerPatchRequest.java, CustomerResponse.java, CustomerWebMapper.java
  src/main/resources/application.yml
  src/test/java/com/bank/customer/
    domain/model/CustomerTest.java                 # F5
    application/CustomerServiceTest.java
    TestcontainersConfiguration.java
    karate/CustomerKarateTest.java
  src/test/resources/application-test.yml, karate/clientes.feature

account-service/
  pom.xml  Dockerfile
  src/main/java/com/bank/account/
    AccountServiceApplication.java
    domain/model/        Account.java, AccountType.java, Movement.java, MovementType.java, CustomerSnapshot.java
    domain/exception/    DomainValidationException.java, InsufficientBalanceException.java, AccountNotFoundException.java,
                         MovementNotFoundException.java, CustomerNotFoundException.java, BusinessRuleException.java,
                         DuplicateAccountException.java, MovementNotEditableException.java
    domain/port/         AccountRepository.java, MovementRepository.java, CustomerSnapshotRepository.java
    application/         AccountService.java, MovementService.java, ReportService.java, CustomerSnapshotService.java
    application/command/ CreateAccountCommand.java, UpdateAccountCommand.java
    application/event/   CustomerEvent.java
    application/report/  AccountStatement.java, AccountSummary.java, StatementLine.java
    infrastructure/persistence/ AccountEntity.java, MovementEntity.java, CustomerSnapshotEntity.java, *JpaRepository.java, *PersistenceAdapter.java
    infrastructure/messaging/   RabbitConfig.java, CustomerEventListener.java
    infrastructure/web/         AccountController.java, MovementController.java, ReportController.java, DateRangeParser.java, GlobalExceptionHandler.java
    infrastructure/web/dto/     AccountRequest, AccountUpdateRequest, AccountPatchRequest, AccountResponse, MovementRequest, MovementUpdateRequest, MovementResponse, ReportResponse, StatementRowResponse
    infrastructure/config/      ClockConfig.java
  src/main/resources/application.yml
  src/test/java/com/bank/account/
    domain/model/AccountTest.java
    application/CustomerSnapshotServiceTest.java, AccountServiceTest.java, MovementServiceTest.java, ReportServiceTest.java
    infrastructure/web/MovementControllerTest.java, ReportControllerTest.java
    TestcontainersConfiguration.java
    integration/MovementFlowIntegrationTest.java  # F6
    karate/AccountKarateTest.java
  src/test/resources/application-test.yml, karate/cuentas-movimientos.feature
```

---

### Task 1: Repository scaffold + Customer domain model (F5)

**Files:**
- Create: `pom.xml`, `.gitignore`, `customer-service/pom.xml`, `customer-service/src/main/java/com/bank/customer/CustomerServiceApplication.java`
- Create: `customer-service/src/main/java/com/bank/customer/domain/model/{Person,Customer,Gender}.java`, `domain/exception/DomainValidationException.java`
- Test: `customer-service/src/test/java/com/bank/customer/domain/model/CustomerTest.java`

**Interfaces:**
- Produces:
  - `enum Gender { MALE, FEMALE, OTHER }`
  - `abstract class Person` — ctor `protected Person(Long id, String name, Gender gender, int age, String identification, String address, String phone)`; getters; `protected void updatePersonalData(String name, Gender gender, int age, String address, String phone)`. Validation (throws `DomainValidationException(String message)`, a `RuntimeException`): name/identification/address not blank; gender non-null; age 18..120; phone matches `^\d{7,15}$`.
  - `class Customer extends Person` — `static Customer create(String name, Gender gender, int age, String identification, String address, String phone, String clientId, String passwordHash)` (active = true); `static Customer restore(Long id, …same…, String clientId, String passwordHash, boolean active)`; `void update(String name, Gender gender, int age, String address, String phone, boolean active)`; `void changePassword(String passwordHash)`; `void activate()`; `void deactivate()`; `boolean isActive()`; `String getClientId()`; `String getPasswordHash()`. `clientId` matches `^[a-zA-Z0-9._-]{3,30}$`; `passwordHash` not blank.

- [ ] **Step 1: Scaffold.** `git init`; root `pom.xml` is a pure aggregator (`packaging pom`, modules `customer-service`, `account-service` — comment out `account-service` until Task 5). `customer-service/pom.xml` uses `spring-boot-starter-parent` 3.5.x, `java.version` 21, deps: web, data-jpa, validation, amqp, actuator, `spring-security-crypto`, `postgresql` (runtime); test: `spring-boot-starter-test`, `spring-boot-testcontainers`, `testcontainers:postgresql`, `testcontainers:rabbitmq`, `testcontainers:junit-jupiter`, `karate-junit5:1.4.1`. `.gitignore`: `target/`, `.idea/`, `*.iml`, `.vscode/`, `.atl/`.

- [ ] **Step 2: Write the failing test** `CustomerTest`:

```java
@Test void create_setsActiveAndKeepsData() {
  Customer c = Customer.create("Jose Lema", Gender.MALE, 35, "1001001001",
      "Otavalo sn y principal", "098254785", "jlema", "hash");
  assertThat(c.isActive()).isTrue();
  assertThat(c.getName()).isEqualTo("Jose Lema");
  assertThat(c.getClientId()).isEqualTo("jlema");
  assertThat(c).isInstanceOf(Person.class);
}
@Test void create_rejectsUnderage()      { assertThatThrownBy(() -> create(age 17)).isInstanceOf(DomainValidationException.class); }
@Test void create_rejectsInvalidPhone()  { /* phone "09-82" */ }
@Test void create_rejectsBlankClientId() { /* clientId " " */ }
@Test void deactivate_setsInactive()     { c.deactivate(); assertThat(c.isActive()).isFalse(); }
@Test void update_keepsClientIdAndIdentification() {
  c.update("Jose L.", Gender.MALE, 36, "Nueva 123", "098254786", false);
  assertThat(c.getClientId()).isEqualTo("jlema");
  assertThat(c.getIdentification()).isEqualTo("1001001001");
  assertThat(c.getAddress()).isEqualTo("Nueva 123");
  assertThat(c.isActive()).isFalse();
}
```

- [ ] **Step 3: Run** `mvn -pl customer-service test -Dtest=CustomerTest` → FAIL (classes missing / compilation error).
- [ ] **Step 4: Implement** `Gender`, `DomainValidationException`, `Person`, `Customer`, `CustomerServiceApplication`. No framework annotations in `domain`.
- [ ] **Step 5: Run** `mvn -pl customer-service test -Dtest=CustomerTest` → PASS (6 tests).
- [ ] **Step 6: Commit** `git add -A && git commit -m "feat(customer): add Person and Customer domain model"`

---

### Task 2: Customer application service + persistence

**Files:**
- Create: `domain/event/{CustomerEvent,CustomerEventType}.java`, `domain/exception/{CustomerNotFoundException,DuplicateCustomerException}.java`, `domain/port/{CustomerRepository,PasswordHasher,CustomerEventPublisher}.java`
- Create: `application/CustomerService.java`, `application/command/*.java`
- Create: `infrastructure/persistence/*`, `infrastructure/security/BCryptPasswordHasher.java`
- Test: `customer-service/src/test/java/com/bank/customer/application/CustomerServiceTest.java`

**Interfaces:**
- Consumes: Task 1 `Customer`, `Gender`.
- Produces:
  - `enum CustomerEventType { CREATED, UPDATED, DELETED }`; `record CustomerEvent(CustomerEventType type, Long customerId, String clientId, String name, boolean active, Instant occurredAt)`.
  - `CustomerNotFoundException(Long id)` message `Cliente no encontrado`; `DuplicateCustomerException(String message)`.
  - `interface CustomerRepository { Customer save(Customer c); Optional<Customer> findById(Long id); List<Customer> findAll(); boolean existsByClientId(String clientId); boolean existsByIdentification(String identification); void delete(Customer c); }`
  - `interface PasswordHasher { String hash(String raw); }`
  - `interface CustomerEventPublisher { void publish(CustomerEvent event); }`
  - `record CreateCustomerCommand(String name, Gender gender, int age, String identification, String address, String phone, String clientId, String password, Boolean active)` (`active` null → true)
  - `record UpdateCustomerCommand(String name, Gender gender, int age, String address, String phone, String password /*nullable*/, boolean active)`
  - `record PatchCustomerCommand(String name, Gender gender, Integer age, String address, String phone, String password, Boolean active)` — null = keep.
  - `@Service @Transactional class CustomerService(CustomerRepository, PasswordHasher, CustomerEventPublisher, Clock)`: `Customer create(CreateCustomerCommand)`, `@Transactional(readOnly=true) Customer getById(Long)`, `List<Customer> getAll()`, `Customer update(Long, UpdateCustomerCommand)`, `Customer patch(Long, PatchCustomerCommand)`, `void delete(Long)`. Each write publishes the matching event with `occurredAt = Instant.now(clock)`.
  - JPA: `PersonEntity` `@Entity @Table(name="person") @Inheritance(strategy=JOINED)` (id `IDENTITY`, columns `name, gender, age, identification, address, phone`); `CustomerEntity extends PersonEntity` `@Table(name="customer") @PrimaryKeyJoinColumn(name="person_id")` (`client_id`, `password_hash`, `active`). `CustomerPersistenceAdapter implements CustomerRepository` maps via `CustomerEntityMapper` (static `toDomain` / `toEntity`).

- [ ] **Step 1: Write failing tests** (Mockito mocks for the three ports, `Clock.fixed(Instant.parse("2026-12-11T10:00:00Z"), UTC)`):
  - `create_hashesPasswordAndPublishesCreated`: hasher returns `"HASH"`; saved customer `getPasswordHash()` == `"HASH"`; `publish` called with `type CREATED, clientId "jlema", active true, occurredAt 2026-12-11T10:00:00Z`.
  - `create_rejectsDuplicateClientId`: `existsByClientId("jlema")` true → `DuplicateCustomerException`; `publish` never called.
  - `create_rejectsDuplicateIdentification`.
  - `getById_unknown_throwsNotFound`: `findById(99L)` empty → `CustomerNotFoundException`.
  - `patch_onlyChangesProvidedFields`: patch with only `active=false` → address unchanged, inactive, `UPDATED` published.
  - `update_withoutPassword_keepsHash`: hasher never called.
  - `delete_publishesDeleted`: `delete` called and `DELETED` event published with that clientId.
- [ ] **Step 2: Run** `mvn -pl customer-service test -Dtest=CustomerServiceTest` → FAIL (compilation).
- [ ] **Step 3: Implement** ports, events, exceptions, commands, `CustomerService`, persistence adapter + mapper, `CustomerJpaRepository extends JpaRepository<CustomerEntity, Long>` (`existsByClientId`, `existsByIdentification`), `BCryptPasswordHasher` (`@Component`, `new BCryptPasswordEncoder()`), and a `@Bean Clock clock()` returning `Clock.systemUTC()` (put in `infrastructure/config/ClockConfig.java`).
- [ ] **Step 4: Run** `mvn -pl customer-service test -Dtest=CustomerServiceTest` → PASS (7 tests).
- [ ] **Step 5: Commit** `feat(customer): add customer use cases and JPA persistence with joined inheritance`

---

### Task 3: Customer REST API + exception handling

**Files:**
- Create: `infrastructure/web/CustomerController.java`, `infrastructure/web/GlobalExceptionHandler.java`, `infrastructure/web/dto/*`
- Create: `src/main/resources/application.yml`
- Test: `customer-service/src/test/java/com/bank/customer/infrastructure/web/CustomerControllerTest.java` (`@WebMvcTest(CustomerController.class)` + `@MockitoBean CustomerService`)

**Interfaces:**
- Consumes: Task 2 `CustomerService` and commands.
- Produces (JSON contract):
  - `CustomerRequest(nombre, genero, edad, identificacion, direccion, telefono, clienteId, contrasena, estado)` — all `@NotBlank`/`@NotNull` except `estado` (default true); `genero` ∈ `MASCULINO|FEMENINO|OTRO` (`@Pattern`); `contrasena` `@Size(min=4)`.
  - `CustomerUpdateRequest(nombre, genero, edad, direccion, telefono, contrasena /*optional*/, estado)`; `CustomerPatchRequest` same fields all optional.
  - `CustomerResponse(Long id, String nombre, String genero, Integer edad, String identificacion, String direccion, String telefono, String clienteId, Boolean estado)` — no password field.
  - `CustomerWebMapper`: `MASCULINO↔MALE`, `FEMENINO↔FEMALE`, `OTRO↔OTHER`.
  - Routes: `POST /api/clientes` → 201 + `Location: /api/clientes/{id}`; `GET /api/clientes`; `GET /api/clientes/{id}`; `PUT /api/clientes/{id}`; `PATCH /api/clientes/{id}`; `DELETE /api/clientes/{id}` → 204.
  - `GlobalExceptionHandler` (`@RestControllerAdvice`, returns `ProblemDetail`): `CustomerNotFoundException`→404; `DuplicateCustomerException`→409; `DomainValidationException`→400; `MethodArgumentNotValidException`→400 with `errors` map; `HttpMessageNotReadableException`→400 `Solicitud mal formada`; `Exception`→500 `Error interno del servidor` (log the exception).
  - `application.yml`: port 8081; datasource `jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/customer_db`, user/pass `${DB_USER:bank}`/`${DB_PASSWORD:bank}`; `ddl-auto: validate`; `open-in-view: false`; rabbit `${RABBIT_HOST:localhost}`; actuator exposes `health`.

- [ ] **Step 1: Write failing tests:**
  - `post_returns201WithLocationAndNoPassword`: response 201, header `Location` ends with `/api/clientes/1`, `$.clienteId == "jlema"`, `$.contrasena` does not exist, `$.genero == "MASCULINO"`.
  - `post_invalidBody_returns400WithErrors`: empty `nombre` → 400, `$.errors.nombre` exists.
  - `get_unknown_returns404ProblemDetail`: service throws `CustomerNotFoundException(99L)` → 404, `$.detail == "Cliente no encontrado"`.
  - `delete_returns204`.
- [ ] **Step 2: Run** `mvn -pl customer-service test -Dtest=CustomerControllerTest` → FAIL.
- [ ] **Step 3: Implement** DTOs, mapper, controller, handler, `application.yml`.
- [ ] **Step 4: Run** `mvn -pl customer-service test -Dtest=CustomerControllerTest` → PASS (4 tests).
- [ ] **Step 5: Commit** `feat(customer): expose /api/clientes CRUD with ProblemDetail error handling`

---

### Task 4: Customer event publishing + Karate suite (Testcontainers)

**Files:**
- Create: `infrastructure/messaging/{RabbitConfig,SpringCustomerEventPublisher,CustomerEventRabbitRelay}.java`
- Test: `src/test/java/com/bank/customer/TestcontainersConfiguration.java`, `karate/CustomerKarateTest.java`, `src/test/resources/application-test.yml`, `src/test/resources/karate/clientes.feature`

**Interfaces:**
- Consumes: Task 2 `CustomerEventPublisher`, `CustomerEvent`.
- Produces:
  - `RabbitConfig`: `TopicExchange customer.events` (durable), `Jackson2JsonMessageConverter` bean, `RabbitTemplate` uses it. Producer declares only the exchange.
  - `SpringCustomerEventPublisher implements CustomerEventPublisher` — delegates to Spring `ApplicationEventPublisher`.
  - `CustomerEventRabbitRelay` — `@TransactionalEventListener(phase = AFTER_COMMIT) void on(CustomerEvent e)` → `rabbitTemplate.convertAndSend("customer.events", "customer." + e.type().name().toLowerCase(), e)`; on `AmqpException` log error with clientId (do not fail the HTTP request).
  - `TestcontainersConfiguration` `@TestConfiguration(proxyBeanMethods=false)`: `@Bean @ServiceConnection PostgreSQLContainer<?>("postgres:16-alpine")`, `@Bean @ServiceConnection RabbitMQContainer("rabbitmq:3.13-management-alpine")`.
  - `application-test.yml`: `spring.jpa.hibernate.ddl-auto: create-drop`.
  - `CustomerKarateTest`: `@SpringBootTest(webEnvironment=RANDOM_PORT) @Import(TestcontainersConfiguration.class) @ActiveProfiles("test")`; `@Karate.Test Karate clientes()` returns `Karate.run("classpath:karate/clientes.feature").systemProperty("baseUrl", "http://localhost:" + port + "/api")`.

- [ ] **Step 1: Write failing feature** `clientes.feature` (`url karate.properties['baseUrl']`). Scenarios:
  - Create Jose Lema (`MASCULINO`, 35, `1001001001`, `Otavalo sn y principal`, `098254785`, `jlema`, `1234`, true) → 201, `match response.contrasena == '#notpresent'`, `match response.estado == true`.
  - Duplicate `jlema` → 409.
  - PATCH `{estado:false}` → 200, `estado == false`, `direccion` unchanged.
  - PUT with new `direccion` → 200.
  - DELETE → 204, then GET → 404.
- [ ] **Step 2: Run** `mvn -pl customer-service test -Dtest=CustomerKarateTest` → FAIL (runner/config missing).
- [ ] **Step 3: Implement** messaging classes, Testcontainers config, test profile, Karate runner.
- [ ] **Step 4: Run** `mvn -pl customer-service test` → all customer-service tests PASS (requires Docker running).
- [ ] **Step 5: Commit** `feat(customer): publish customer events after commit and add Karate suite`

---

### Task 5: Account-service scaffold + Account/Movement domain

**Files:**
- Modify: `pom.xml` (enable `account-service` module)
- Create: `account-service/pom.xml` (same deps as customer-service minus `spring-security-crypto`, plus `org.awaitility:awaitility` test), `AccountServiceApplication.java`
- Create: `domain/model/{Account,AccountType,Movement,MovementType,CustomerSnapshot}.java`, `domain/exception/*.java`
- Test: `account-service/src/test/java/com/bank/account/domain/model/AccountTest.java`

**Interfaces:**
- Produces:
  - `enum AccountType { SAVINGS("Ahorros"), CHECKING("Corriente"); String label(); static AccountType fromLabel(String) }` — unknown label → `DomainValidationException`.
  - `enum MovementType { DEPOSIT("Deposito"), WITHDRAWAL("Retiro"); String label(); static MovementType of(BigDecimal value) }`.
  - `record CustomerSnapshot(String clientId, String name, boolean active, Instant updatedAt)`.
  - `class Movement`: `static Movement create(String accountNumber, LocalDateTime date, BigDecimal value, BigDecimal balance)`; `static Movement restore(Long id, String accountNumber, LocalDateTime date, MovementType type, BigDecimal value, BigDecimal balance)`; getters; `BigDecimal balanceBefore()` = `balance - value`; package-private `void revise(BigDecimal newValue, BigDecimal newBalance)` (re-derives type).
  - `class Account`: `static Account open(String number, AccountType type, BigDecimal initialBalance, String clientId)` (active, `availableBalance = initialBalance`; number `^\d{6,10}$`; `initialBalance >= 0`; all scaled to 2); `static Account restore(Long id, String number, AccountType type, BigDecimal initialBalance, BigDecimal availableBalance, boolean active, String clientId)`; `Movement applyMovement(BigDecimal value, LocalDateTime at)`; `void reviseMovement(Movement latest, BigDecimal newValue)`; `void changeType(AccountType)`; `void activate()`; `void deactivate()`; getters.
  - Exceptions (all `RuntimeException`): `DomainValidationException(msg)`; `InsufficientBalanceException()` message `Saldo no disponible`; `BusinessRuleException(msg)` (used for `Cuenta inactiva`, `Cliente inactivo`); `AccountNotFoundException(String number)` `Cuenta no encontrada`; `MovementNotFoundException(Long id)` `Movimiento no encontrado`; `CustomerNotFoundException(String clientId)` `Cliente no encontrado`; `DuplicateAccountException(String number)` `La cuenta ya existe`; `MovementNotEditableException()` `Solo se puede modificar el último movimiento de la cuenta`.
  - Rules in `applyMovement`: inactive → `BusinessRuleException("Cuenta inactiva")`; `value == 0` → `DomainValidationException("El valor del movimiento no puede ser cero")`; `available + value < 0` → `InsufficientBalanceException`; else update available and return the new movement.

- [ ] **Step 1: Write failing tests** `AccountTest` (`at = LocalDateTime.of(2022,2,10,9,0)`):
  - `deposit_increasesBalance`: open `225487` CHECKING 100 → `applyMovement(600)` → available `700.00`, movement type `DEPOSIT`, balance `700.00`.
  - `withdrawalToExactlyZero_isAllowed`: `496825` SAVINGS 540, apply −540 → available `0.00`, type `WITHDRAWAL`.
  - `withdrawalBeyondBalance_throwsSaldoNoDisponible`: `495878` 0, apply −1 → `InsufficientBalanceException` with message `"Saldo no disponible"`; available still `0.00`.
  - `zeroValue_isRejected` → `DomainValidationException`.
  - `inactiveAccount_rejectsMovement` → `BusinessRuleException`.
  - `reviseMovement_recomputesFromBalanceBefore`: 2000, apply −575 (balance 1425), revise to −1000 → available `1000.00`, movement value `-1000.00`, balance `1000.00`.
  - `reviseMovement_intoNegative_throwsSaldoNoDisponible`: same account, revise to −2500 → `InsufficientBalanceException`, available still `1425.00`.
  - `fromLabel_unknown_throws`: `AccountType.fromLabel("Plazo")`.
- [ ] **Step 2: Run** `mvn -pl account-service test -Dtest=AccountTest` → FAIL.
- [ ] **Step 3: Implement** the domain classes.
- [ ] **Step 4: Run** `mvn -pl account-service test -Dtest=AccountTest` → PASS (8 tests).
- [ ] **Step 5: Commit** `feat(account): add Account and Movement domain with balance rules`

---

### Task 6: Customer snapshot read model (async consumer)

**Files:**
- Create: `domain/port/CustomerSnapshotRepository.java`, `domain/port/AccountRepository.java` (full interface, used here for `deactivateAllByClientId`)
- Create: `application/event/CustomerEvent.java`, `application/CustomerSnapshotService.java`
- Create: `infrastructure/persistence/{CustomerSnapshotEntity,CustomerSnapshotJpaRepository,CustomerSnapshotPersistenceAdapter}.java`
- Create: `infrastructure/messaging/{RabbitConfig,CustomerEventListener}.java`, `infrastructure/config/ClockConfig.java`
- Test: `account-service/src/test/java/com/bank/account/application/CustomerSnapshotServiceTest.java`

**Interfaces:**
- Consumes: Task 5 `CustomerSnapshot`, `Account`.
- Produces:
  - `record CustomerEvent(String type, Long customerId, String clientId, String name, boolean active, Instant occurredAt)` — JSON per Global Constraints.
  - `interface CustomerSnapshotRepository { CustomerSnapshot save(CustomerSnapshot s); Optional<CustomerSnapshot> findByClientId(String clientId); }`
  - `interface AccountRepository { Account save(Account a); Optional<Account> findByNumber(String number); Optional<Account> findByNumberForUpdate(String number); List<Account> findAll(); List<Account> findByClientId(String clientId); boolean existsByNumber(String number); void deactivateAllByClientId(String clientId); }` (adapter implemented in Task 7; Task 6 tests mock it).
  - `@Service @Transactional class CustomerSnapshotService(CustomerSnapshotRepository, AccountRepository)`: `void handle(CustomerEvent event)`. `CREATED`/`UPDATED` → upsert `(clientId, name, active, occurredAt)`; `DELETED` → upsert with `active=false` and `accountRepository.deactivateAllByClientId(clientId)`. If an existing snapshot has `updatedAt` after `event.occurredAt()` → ignore (no save, no deactivation).
  - `RabbitConfig`: declares exchange `customer.events`, queue `account-service.customer-events` (durable, `x-dead-letter-exchange=customer.events.dlx`), binding `customer.*`, DLX `customer.events.dlx` (direct/fanout) + DLQ `account-service.customer-events.dlq`; JSON converter. `application.yml` listener retry: `spring.rabbitmq.listener.simple.retry.enabled=true`, `max-attempts=3`, `initial-interval=1s`, `multiplier=2`, `default-requeue-rejected=false`.
  - `CustomerEventListener`: `@RabbitListener(queues = "account-service.customer-events") void on(CustomerEvent e)` → `service.handle(e)`.
  - `CustomerSnapshotEntity` `@Table(name="customer_snapshot")`: `client_id` PK, `name`, `active`, `updated_at`.

- [ ] **Step 1: Write failing tests** (mock both repos):
  - `created_savesSnapshot`.
  - `sameEventTwice_isIdempotent`: second handle with existing snapshot of equal `updatedAt` → saved snapshot equals first (upsert, no exception).
  - `olderEvent_isIgnored`: existing `updatedAt` 10:05, event 10:00 → `save` never called.
  - `deleted_marksInactiveAndDeactivatesAccounts`: `deactivateAllByClientId("jlema")` called; saved snapshot `active == false`.
  - `deletedForUnknownClient_doesNotThrow`.
- [ ] **Step 2: Run** `mvn -pl account-service test -Dtest=CustomerSnapshotServiceTest` → FAIL.
- [ ] **Step 3: Implement** the classes above and `account-service/src/main/resources/application.yml` (port 8082, `account_db`, same env-var pattern as customer-service, `ddl-auto: validate`, `open-in-view: false`, retry config, actuator `health`).
- [ ] **Step 4: Run** `mvn -pl account-service test -Dtest=CustomerSnapshotServiceTest` → PASS (5 tests).
- [ ] **Step 5: Commit** `feat(account): consume customer events into local snapshot with retry and DLQ`

---

### Task 7: Accounts — persistence, use cases, `/api/cuentas`

**Files:**
- Create: `infrastructure/persistence/{AccountEntity,AccountJpaRepository,AccountPersistenceAdapter}.java`
- Create: `application/AccountService.java`, `application/command/{CreateAccountCommand,UpdateAccountCommand}.java`
- Create: `infrastructure/web/{AccountController,GlobalExceptionHandler}.java`, `infrastructure/web/dto/{AccountRequest,AccountUpdateRequest,AccountPatchRequest,AccountResponse}.java`
- Test: `account-service/src/test/java/com/bank/account/application/AccountServiceTest.java`

**Interfaces:**
- Consumes: Task 6 `AccountRepository`, `CustomerSnapshotRepository`; Task 5 domain.
- Produces:
  - `AccountEntity` `@Table(name="account")`: `id` IDENTITY, `number` unique, `account_type` (`@Enumerated(STRING)`), `initial_balance`, `available_balance`, `active`, `client_id`, `@Version Long version`.
  - `AccountJpaRepository`: `Optional<AccountEntity> findByNumber(String)`; `@Lock(PESSIMISTIC_WRITE) @Query("select a from AccountEntity a where a.number = :number") Optional<AccountEntity> findByNumberForUpdate(String number)`; `List<AccountEntity> findByClientId(String)`; `boolean existsByNumber(String)`; `@Modifying @Query("update AccountEntity a set a.active = false where a.clientId = :clientId") int deactivateAllByClientId(String clientId)`.
  - `record CreateAccountCommand(String number, AccountType type, BigDecimal initialBalance, Boolean active, String clientId)`; `record UpdateAccountCommand(AccountType type, Boolean active)` (null = keep).
  - `@Service @Transactional class AccountService(AccountRepository, CustomerSnapshotRepository)`: `Account create(CreateAccountCommand)` (snapshot missing → `CustomerNotFoundException`; inactive → `BusinessRuleException("Cliente inactivo")`; number exists → `DuplicateAccountException`; `active=false` in command → deactivate after open); `Account getByNumber(String)`; `List<Account> getAll(String clientIdOrNull)`; `Account update(String number, UpdateAccountCommand)`.
  - DTOs: `AccountRequest(numeroCuenta, tipoCuenta, saldoInicial, estado, clienteId)` (`tipoCuenta` `Ahorros|Corriente`, `saldoInicial` `@PositiveOrZero`); `AccountUpdateRequest(tipoCuenta, estado)` both `@NotNull`; `AccountPatchRequest(tipoCuenta, estado)` optional; `AccountResponse(String numeroCuenta, String tipoCuenta, BigDecimal saldoInicial, BigDecimal saldoDisponible, Boolean estado, String clienteId)`.
  - Routes: `POST /api/cuentas` 201 + Location `/api/cuentas/{numeroCuenta}`; `GET /api/cuentas[?clienteId=]`; `GET /api/cuentas/{numeroCuenta}`; `PUT` and `PATCH /api/cuentas/{numeroCuenta}`.
  - `GlobalExceptionHandler` (account-service): `*NotFoundException`→404; `DuplicateAccountException`, `MovementNotEditableException`→409; `InsufficientBalanceException`, `BusinessRuleException`→422; `DomainValidationException`, `MethodArgumentNotValidException` (+`errors`), `HttpMessageNotReadableException`, `MissingServletRequestParameterException`, `IllegalArgumentException` →400; `Exception`→500. `detail` = exception message.

- [ ] **Step 1: Write failing tests** `AccountServiceTest`:
  - `create_unknownCustomer_throwsCustomerNotFound` (Review Focus 2): `findByClientId("ghost")` empty → `CustomerNotFoundException`, `save` never called.
  - `create_inactiveCustomer_throwsBusinessRule`.
  - `create_duplicateNumber_throwsDuplicate`.
  - `create_ok_setsAvailableEqualsInitial`: `585545`, CHECKING, 1000, `jlema` → available `1000.00`.
  - `update_onlyChangesProvidedFields`: `UpdateAccountCommand(null, false)` → type unchanged, inactive.
- [ ] **Step 2: Run** `mvn -pl account-service test -Dtest=AccountServiceTest` → FAIL.
- [ ] **Step 3: Implement** persistence adapter (implements the full `AccountRepository`), service, DTOs + mapper (labels via `AccountType.fromLabel`/`label()`), controller, handler.
- [ ] **Step 4: Run** `mvn -pl account-service test -Dtest=AccountServiceTest` → PASS (5 tests).
- [ ] **Step 5: Commit** `feat(account): add /api/cuentas with customer snapshot validation`

---

### Task 8: Movements — F2/F3, `/api/movimientos`

**Files:**
- Create: `domain/port/MovementRepository.java`, `infrastructure/persistence/{MovementEntity,MovementJpaRepository,MovementPersistenceAdapter}.java`
- Create: `application/MovementService.java`
- Create: `infrastructure/web/MovementController.java`, `infrastructure/web/dto/{MovementRequest,MovementUpdateRequest,MovementResponse}.java`
- Test: `application/MovementServiceTest.java`, `infrastructure/web/MovementControllerTest.java`

**Interfaces:**
- Consumes: Task 7 `AccountRepository.findByNumberForUpdate`, handler; Task 5 `Account.applyMovement`, `reviseMovement`.
- Produces:
  - `interface MovementRepository { Movement save(Movement m); Optional<Movement> findById(Long id); List<Movement> findAll(); List<Movement> findByAccountNumber(String number); Optional<Movement> findLatestByAccountNumber(String number); List<Movement> findByAccountNumbersBetween(Collection<String> numbers, LocalDateTime from, LocalDateTime toExclusive); }` — last method ordered by date desc, then id desc. Latest = max date, tie broken by max id.
  - `MovementEntity` `@Table(name="movement")`: `id`, `@ManyToOne(fetch=LAZY) account` (`account_id`), `movement_date`, `movement_type`, `amount`, `balance`.
  - `@Service @Transactional class MovementService(AccountRepository, MovementRepository, Clock)`: `Movement register(String accountNumber, BigDecimal value)` (uses `findByNumberForUpdate`, `LocalDateTime.now(clock)`, saves movement and account); `Movement getById(Long)`; `List<Movement> getAll(String accountNumberOrNull)`; `Movement update(Long id, BigDecimal newValue)` (locks the account; if movement is not `findLatestByAccountNumber` → `MovementNotEditableException`).
  - DTOs: `MovementRequest(@NotBlank numeroCuenta, @NotNull valor)`; `MovementUpdateRequest(@NotNull valor)`; `MovementResponse(Long id, LocalDateTime fecha, String tipoMovimiento, BigDecimal valor, BigDecimal saldo, String numeroCuenta)`.
  - Routes: `POST /api/movimientos` 201; `GET /api/movimientos[?numeroCuenta=]`; `GET /api/movimientos/{id}`; `PUT /api/movimientos/{id}`.

- [ ] **Step 1: Write failing tests**
  - `MovementServiceTest`: `register_withdrawal_updatesBalanceAndPersists` (478758, 2000, −575 → movement balance `1425.00`, account saved with available `1425.00`); `register_unknownAccount_throwsNotFound`; `register_overdraft_throwsAndPersistsNothing` (no `save` on either repo); `update_notLatest_throwsNotEditable`.
  - `MovementControllerTest` (`@WebMvcTest`, mocked service throws `InsufficientBalanceException`): `post_overdraft_returns422SaldoNoDisponible` → status 422, content type `application/problem+json`, `$.detail == "Saldo no disponible"`; `post_missingValor_returns400`.
- [ ] **Step 2: Run** `mvn -pl account-service test -Dtest='MovementServiceTest,MovementControllerTest'` → FAIL.
- [ ] **Step 3: Implement** port, persistence, service, DTOs, controller.
- [ ] **Step 4: Run** same command → PASS (6 tests).
- [ ] **Step 5: Commit** `feat(account): register movements with balance check and Saldo no disponible error`

---

### Task 9: Account statement report — F4, `/api/reportes`

**Files:**
- Create: `application/report/{AccountStatement,AccountSummary,StatementLine}.java`, `application/ReportService.java`
- Create: `infrastructure/web/{ReportController,DateRangeParser}.java`, `infrastructure/web/dto/{ReportResponse,StatementRowResponse}.java`
- Test: `application/ReportServiceTest.java`, `infrastructure/web/ReportControllerTest.java`

**Interfaces:**
- Consumes: `AccountRepository.findByClientId`, `MovementRepository.findByAccountNumbersBetween`, `CustomerSnapshotRepository.findByClientId`.
- Produces:
  - `record AccountSummary(String accountNumber, AccountType type, BigDecimal initialBalance, BigDecimal availableBalance, boolean active)`
  - `record StatementLine(LocalDateTime date, String customerName, String accountNumber, AccountType type, BigDecimal balanceBefore, boolean active, BigDecimal value, BigDecimal balanceAfter)`
  - `record AccountStatement(String clientId, String customerName, LocalDate from, LocalDate to, List<AccountSummary> accounts, List<StatementLine> lines)`
  - `@Service @Transactional(readOnly=true) class ReportService`: `AccountStatement generate(String clientId, LocalDate from, LocalDate to)` — unknown client → `CustomerNotFoundException`; `from.isAfter(to)` → `DomainValidationException("Rango de fechas inválido")`; query window `[from 00:00, to+1day 00:00)`; no accounts → skip movement query, empty lists.
  - `DateRangeParser.parse(String fecha) → record DateRange(LocalDate from, LocalDate to)` — format `yyyy-MM-dd,yyyy-MM-dd`; a single date means from = to; otherwise `IllegalArgumentException("Formato de fecha inválido. Use fecha=yyyy-MM-dd,yyyy-MM-dd")`.
  - `GET /api/reportes?fecha=…&cliente=…` → `ReportResponse(String clienteId, String cliente, LocalDate fechaInicio, LocalDate fechaFin, List<AccountSummaryResponse> cuentas, List<StatementRowResponse> movimientos)`; `AccountSummaryResponse(numeroCuenta, tipo, saldoInicial, saldoDisponible, estado)` (nested record in `ReportResponse`); `StatementRowResponse` uses `@JsonProperty` with exactly `"Fecha"` (`d/M/yyyy` string), `"Cliente"`, `"Numero Cuenta"`, `"Tipo"`, `"Saldo Inicial"`, `"Estado"`, `"Movimiento"`, `"Saldo Disponible"`.

- [ ] **Step 1: Write failing tests**
  - `ReportServiceTest`: Marianela fixture (225487 Corriente 100 → +600 on 2022-02-10 10:00; 496825 Ahorros 540 → −540 on 2022-02-08 09:00), range 2022-02-01..2022-02-10 → 2 lines, first is 225487 with `balanceBefore 100.00`, `value 600.00`, `balanceAfter 700.00`; second 496825 `540.00 / -540.00 / 0.00`; accounts list size 2. Verify movement repo called with `toExclusive = 2022-02-11T00:00` (end day included — Review Focus 5). `generate_invertedRange_throws`. `generate_clientWithoutAccounts_returnsEmptyLists`.
  - `ReportControllerTest` (`@WebMvcTest`): `get_returnsExampleJsonKeys` → `$.movimientos[0].Fecha == "10/2/2022"`, `$.movimientos[0]['Numero Cuenta'] == "225487"`, `$.movimientos[0]['Saldo Disponible'] == 700.00`; `get_malformedFecha_returns400`; `get_missingCliente_returns400`.
- [ ] **Step 2: Run** `mvn -pl account-service test -Dtest='ReportServiceTest,ReportControllerTest'` → FAIL.
- [ ] **Step 3: Implement** records, service, parser, DTOs, controller.
- [ ] **Step 4: Run** same command → PASS (6 tests).
- [ ] **Step 5: Commit** `feat(account): add account statement report at /api/reportes`

---

### Task 10: Integration test (F6) + Karate suite for account-service

**Files:**
- Test: `account-service/src/test/java/com/bank/account/TestcontainersConfiguration.java`, `integration/MovementFlowIntegrationTest.java`, `karate/AccountKarateTest.java`, `src/test/resources/application-test.yml`, `src/test/resources/karate/cuentas-movimientos.feature`

**Interfaces:**
- Consumes: everything in account-service; RabbitMQ contract from Global Constraints.
- Produces: no production code. If a test exposes a bug, fix it in the owning class within this task.

- [ ] **Step 1: Write the tests**
  - `MovementFlowIntegrationTest` (`@SpringBootTest(webEnvironment=RANDOM_PORT)`, `@Import(TestcontainersConfiguration.class)`, `@ActiveProfiles("test")`, `TestRestTemplate`, `RabbitTemplate`):
    - `customerEvent_thenAccountAndMovements_endToEnd`: send `CustomerEvent("CREATED", 1L, "mmontalvo", "Marianela Montalvo", true, now)` to `customer.events` / `customer.created`; Awaitility (≤10 s) until `POST /api/cuentas` 225487 Corriente 100 returns 201; `POST /api/movimientos` +600 → 201, `saldo == 700.00`; `POST` −701 → 422 with `detail == "Saldo no disponible"`; `GET /api/reportes?fecha={today},{today}&cliente=mmontalvo` → 1 row, `Saldo Disponible == 700.00`.
    - `concurrentWithdrawals_doNotLoseUpdates` (Review Focus 1): account balance 1000; two threads (`CountDownLatch` start gate) each `POST −600` → statuses are exactly one 201 and one 422; `GET /api/cuentas/{n}` `saldoDisponible == 400.00`.
  - `cuentas-movimientos.feature` (Background: test runner first publishes CREATED events for `jlema`, `mmontalvo`, `josorio` via `RabbitTemplate` and awaits snapshots before `Karate.run`): create the spec's accounts (478758, 225487, 495878, 496825, 585545); movements −575, +600, +150, −540 → expected balances 1425, 700, 150, 0; −1 on 496825 → 422 `Saldo no disponible`; PUT latest movement of 478758 to −1000 → `saldo == 1000`; report for `mmontalvo` today → 2 rows.
- [ ] **Step 2: Run** `mvn -pl account-service test -Dtest='MovementFlowIntegrationTest,AccountKarateTest'` → expected PASS; any FAIL is a real bug: fix in the owning class and re-run.
- [ ] **Step 3: Run** `mvn test` from the root → all tests of both services PASS.
- [ ] **Step 4: Commit** `test(account): add end-to-end integration test and Karate suite`

---

### Task 11: BaseDatos.sql + Docker (F7)

**Files:**
- Create: `BaseDatos.sql`, `docker-compose.yml`, `customer-service/Dockerfile`, `account-service/Dockerfile`, `.dockerignore` in each service (`target/`)

**Interfaces:**
- Consumes: JPA entity mappings of Tasks 2, 6, 7, 8 (schema must pass `ddl-auto=validate`).
- Produces:
  - `BaseDatos.sql` (psql syntax, runs from `/docker-entrypoint-initdb.d`): `CREATE DATABASE customer_db; CREATE DATABASE account_db;` then `\connect customer_db` → `person(id BIGSERIAL PK, name VARCHAR(100) NOT NULL, gender VARCHAR(10) NOT NULL, age INT NOT NULL CHECK (age BETWEEN 18 AND 120), identification VARCHAR(20) NOT NULL UNIQUE, address VARCHAR(200) NOT NULL, phone VARCHAR(15) NOT NULL)`, `customer(person_id BIGINT PK REFERENCES person(id) ON DELETE CASCADE, client_id VARCHAR(30) NOT NULL UNIQUE, password_hash VARCHAR(100) NOT NULL, active BOOLEAN NOT NULL)`; `\connect account_db` → `customer_snapshot(client_id VARCHAR(30) PK, name VARCHAR(100) NOT NULL, active BOOLEAN NOT NULL, updated_at TIMESTAMP WITH TIME ZONE NOT NULL)`, `account(id BIGSERIAL PK, number VARCHAR(10) NOT NULL UNIQUE, account_type VARCHAR(20) NOT NULL, initial_balance NUMERIC(15,2) NOT NULL CHECK (initial_balance >= 0), available_balance NUMERIC(15,2) NOT NULL CHECK (available_balance >= 0), active BOOLEAN NOT NULL, client_id VARCHAR(30) NOT NULL, version BIGINT NOT NULL DEFAULT 0)` + index on `client_id`; `movement(id BIGSERIAL PK, account_id BIGINT NOT NULL REFERENCES account(id), movement_date TIMESTAMP NOT NULL, movement_type VARCHAR(20) NOT NULL, amount NUMERIC(15,2) NOT NULL, balance NUMERIC(15,2) NOT NULL)` + index `(account_id, movement_date)`. Column types must match the entities (`Instant` ↔ `timestamptz`).
  - Dockerfile (both): stage 1 `maven:3.9-eclipse-temurin-21` → `mvn -B -q package -DskipTests`; stage 2 `eclipse-temurin:21-jre-alpine`, non-root user, `EXPOSE 8081|8082`, `ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","/app/app.jar"]`.
  - `docker-compose.yml`: `postgres` (`postgres:16-alpine`, `POSTGRES_USER/PASSWORD=bank`, volume `./BaseDatos.sql:/docker-entrypoint-initdb.d/BaseDatos.sql:ro`, healthcheck `pg_isready -U bank`); `rabbitmq` (`rabbitmq:3.13-management-alpine`, ports 5672/15672, healthcheck `rabbitmq-diagnostics -q ping`); `customer-service` and `account-service` (build from their dirs, env `DB_HOST=postgres`, `RABBIT_HOST=rabbitmq`, `depends_on` both with `condition: service_healthy`, ports 8081/8082, healthcheck on `/actuator/health`).

- [ ] **Step 1: Write** the four files.
- [ ] **Step 2: Run** `docker compose up -d --build` then `docker compose ps` → all four `healthy` (if a service exits, `docker compose logs <service>`; a `SchemaManagementException` means `BaseDatos.sql` drifted from the entities — fix the script).
- [ ] **Step 3: Smoke test:** `POST http://localhost:8081/api/clientes` (Jose Lema) → 201; within a few seconds `POST http://localhost:8082/api/cuentas` 478758 Ahorros 2000 `jlema` → 201; `POST http://localhost:8082/api/movimientos` `{numeroCuenta:"478758", valor:-3000}` → 422 `Saldo no disponible`.
- [ ] **Step 4: Run** `docker compose down -v`.
- [ ] **Step 5: Commit** `feat: add BaseDatos.sql and docker compose deployment`

---

### Task 12: Postman collection + README

**Files:**
- Create: `postman/banking-microservices.postman_collection.json`, `README.md`

**Interfaces:**
- Consumes: all endpoints and the use-case data.
- Produces:
  - Postman v2.1 collection, variables `customerUrl = http://localhost:8081/api`, `accountUrl = http://localhost:8082/api`. Folders in use-case order: 1 Clientes (create the 3 customers with clientIds `jlema`, `mmontalvo`, `josorio`, identifications `1001001001..3`, gender/age invented; GET all/by id, PUT, PATCH, DELETE on a 4th throwaway customer), 2 Cuentas (4 accounts + 585545), 3 Movimientos (the 4 movements + overdraft case expecting 422), 4 Reportes (`{{accountUrl}}/reportes?fecha={{today}},{{today}}&cliente=mmontalvo`, with a pre-request script that sets `today`). Each request has a `pm.test` on status code; the overdraft test also asserts `pm.response.json().detail === "Saldo no disponible"`. Store customer ids from create responses in collection variables.
  - `README.md` (Spanish): architecture diagram (ASCII or Mermaid) of both services + RabbitMQ + Postgres; how to run (`docker compose up -d --build`), how to test (`mvn test`, needs Docker), Postman import; endpoint table; key decisions (from "Decisions" section); error format; and a section *Rendimiento, escalabilidad y resiliencia*: stateless services → horizontal scaling; local read model avoids sync calls; pessimistic lock per account; indexes; listener retry + DLQ; idempotent consumer; next steps: transactional outbox, circuit breaker (Resilience4j) for any future sync call, pagination on list endpoints, caching, API gateway, observability.
- [ ] **Step 1: Write** both files.
- [ ] **Step 2: Verify** with the stack up (`docker compose up -d --build`): run the collection with `npx newman run postman/banking-microservices.postman_collection.json` → 0 failed assertions. Then `docker compose down -v`.
- [ ] **Step 3: Commit** `docs: add Postman collection and README with deployment guide`
