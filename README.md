# LSEG Publisher (Spring Boot + Angular)

Production-oriented reference implementation: consume basket prices from **Solace** (partitioned queue), preserve **per-basket ordering** with **Java 21 virtual threads**, publish to **LSEG** via an **EMA-shaped HTTP adapter** (swap in the official EMA SDK when available), expose **REST** for the Angular UI, and track shared **workflow status** in **PostgreSQL** or **Microsoft SQL Server** (JDBC upserts). **Prometheus / Grafana** and **Docker / Kubernetes** assets are included.

Detailed diagrams: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Modules

| Path | Purpose |
|------|---------|
| `lseg-publisher-service` | Spring Boot 3.4, Java 21, JMS, JDBC, Actuator/Prometheus |
| `lseg-publisher-ui` | Angular 19 dashboard (workflow + prices + manual publish) |

## Configuration profiles (`dev` / `uat` / `prod`)

The API loads shared settings from [lseg-publisher-service/src/main/resources/application.yml](lseg-publisher-service/src/main/resources/application.yml) and **environment-specific** overrides from:

| File | Purpose |
|------|---------|
| [application-dev.yml](lseg-publisher-service/src/main/resources/application-dev.yml) | Local Postgres + Solace + EMA WireMock on `localhost` (defaults for laptop + Docker Compose deps). |
| [application-uat.yml](lseg-publisher-service/src/main/resources/application-uat.yml) | Non-prod shared env: **required** JDBC + Solace + `LSEG_EMA_HTTP_BASE_URL` via env vars (see table below). Optional defaults for pool sizes, queue name, CORS. |
| [application-prod.yml](lseg-publisher-service/src/main/resources/application-prod.yml) | Production: same bindings as UAT; **stricter** (root log `WARN`; DB schema not auto-applied — own `workflow_status` via migrations). **`APP_CORS_ALLOWED_ORIGINS`** must be set. |

Activate with **`SPRING_PROFILES_ACTIVE`** (or `-Dspring-boot.run.profiles=`). If unset, **`local`** is the default (`spring.profiles.default`: H2 in memory, Solace off). Use **`dev`** when PostgreSQL and Solace are up on localhost (e.g. Docker Compose).

**Legacy:** profile **`docker`** is a **group** that includes **`uat`**, so older `SPRING_PROFILES_ACTIVE=docker` still works.

**UAT / prod — typical env vars**

| Variable | Purpose |
|----------|---------|
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | PostgreSQL (or compatible) JDBC |
| `SOLACE_JMS_HOST`, `SOLACE_JMS_MSG_VPN`, `SOLACE_JMS_CLIENT_USERNAME`, `SOLACE_JMS_CLIENT_PASSWORD` | Solace JMS |
| `LSEG_EMA_HTTP_BASE_URL` | EMA HTTP adapter when `LSEG_EMA_MODE=http-proxy` (default) |
| `LSEG_EMA_OUTBOUND_PUBLISH_ENABLED` | `false` in dev/UAT by default: **no HTTP** to the EMA adapter. **`true` in prod** by default; set `false` for a kill-switch. |
| `APP_CORS_ALLOWED_ORIGINS` | **Required in prod** — comma-separated UI origins |
| `LSEG_PRICE_THRESHOLD_ENABLED`, `LSEG_PRICE_THRESHOLD_MAX_PERCENT`, … | Optional; see `application-uat.yml` / `application-prod.yml` |

Other profiles (`local`, `local-docker`, `sqlserver`, `solace-basic`, …) stay available and can be **combined** (e.g. `uat,solace-basic`).

## Maven

The API module includes the [Maven Wrapper](https://maven.apache.org/wrapper/). From `lseg-publisher-service`, use **`./mvnw`** (macOS, Linux, Git Bash) or **`.\mvnw.cmd`** (Windows CMD) anywhere you would run **`mvn`** if Apache Maven is not on your `PATH`. The first run downloads Maven 3.9.9 into your local wrapper cache.

**Windows PowerShell:** unquoted `-D…` arguments that contain **dots** are split before they reach Maven (e.g. you get `.run.profiles=local` as a bogus lifecycle phase). Prefer **`.\mvnw.ps1`** with the same arguments you would use for `mvn` — it rejoins those fragments and calls `mvnw.cmd`. Example: `.\mvnw.ps1 spring-boot:run -Dspring-boot.run.profiles=local`. Other options:

- **`.\run-spring.ps1`** — default profile `local`, or `.\run-spring.ps1 local-docker,solace-basic`
- **Quote the `-D`:** `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"`
- **Stop parsing:** `.\mvnw.cmd --% spring-boot:run -Dspring-boot.run.profiles=local`
- **No `-D`:** `$env:SPRING_PROFILES_ACTIVE = 'local'; .\mvnw.cmd spring-boot:run`

## Quick start (no Solace)

```bash
cd lseg-publisher-service
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```

PowerShell (same folder): `.\mvnw.ps1 spring-boot:run -Dspring-boot.run.profiles=local`, or `.\run-spring.ps1`, or the quoted `.\mvnw.cmd` line above.

```bash
cd lseg-publisher-ui
npm start
```

Open `http://localhost:4200` (dev server proxies `/api` to `http://localhost:8080` via [lseg-publisher-ui/proxy.conf.json](lseg-publisher-ui/proxy.conf.json)).

## Option: test locally (Docker deps + Spring profiles)

One script brings up dependencies and prints exact Maven wrapper / `npm` commands:

- **Windows:** `pwsh scripts/local-test.ps1` (default: Postgres + WireMock only). Use `-Mode solace` to add the broker, `-Mode full` to add Prometheus/Grafana, `-RunApi` to start the API in the same window.
- **macOS/Linux/Git Bash:** `chmod +x scripts/local-test.sh && ./scripts/local-test.sh minimal`

Spring profiles for the API on the **host** (while containers run):

| Profile | Use case |
|---------|----------|
| `local-docker-nosolace` | Postgres (`localhost:5432`) + EMA WireMock (`18089`), Solace **off** |
| `local-docker` | Same + Solace JMS (`tcp://localhost:55555`); set `SOLACE_JMS_CLIENT_USERNAME` / `SOLACE_JMS_CLIENT_PASSWORD` |
| `local-docker` + `solace-basic` | Explicit **username/password** auth (`AUTHENTICATION_SCHEME_BASIC` via `solace.jms.api-properties`) |
| `local-docker` + `solace-kerberos` | **Kerberos** (`AUTHENTICATION_SCHEME_GSS_KRB`); requires `krb5.conf`, `jaas.conf`, and JVM flags (see below) |

Example (password, with Solace):

```bash
export SOLACE_JMS_CLIENT_USERNAME=default
export SOLACE_JMS_CLIENT_PASSWORD=default
cd lseg-publisher-service
./mvnw spring-boot:run -Dspring-boot.run.profiles=local-docker,solace-basic
```

Example (Kerberos — adjust paths and principal):

```bash
export JAVA_TOOL_OPTIONS="-Djava.security.krb5.conf=/etc/krb5.conf -Djava.security.auth.login.config=/etc/solace/jaas.conf"
export SOLACE_JMS_CLIENT_USERNAME=mySolaceClientUsername
cd lseg-publisher-service
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local-docker,solace-kerberos"
```

Sample JAAS / `krb5` templates: [docker/kerberos/jaas.conf.example](docker/kerberos/jaas.conf.example), [docker/kerberos/krb5.conf.example](docker/kerberos/krb5.conf.example). Confirm property names with your Solace JMS version ([SupportedProperty](https://docs.solace.com/API-Developer-Online-Ref-Documentation/jms/com/solacesystems/jms/SupportedProperty.html)).

## Local stack (Postgres, Solace, EMA WireMock, Prometheus, Grafana)

```bash
docker compose up -d postgres solace ema-proxy prometheus grafana
```

- PostgreSQL: `localhost:5432` (user/password `lseg` / `lseg`, DB `lseg_publisher`)
- Solace broker: `tcp://localhost:55555` (admin UI `http://localhost:8088` — port avoids clash with the API on 8080)
- EMA HTTP proxy (WireMock): `http://localhost:18089`
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (admin / admin)

Create a durable queue in Solace matching `solace.jms.queue` (default `basket/prices/v1`) and grant the JMS user consume permission.

Run the API on the host against Docker infra (set profile **`dev`** explicitly; default alone is **`local`**):

```bash
cd lseg-publisher-service
./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Docker images (API + UI)

```bash
docker compose --profile app up -d --build
```

- API: `http://localhost:8080`
- UI (nginx → API): `http://localhost:4200`

Prometheus in compose scrapes `publisher:8080` ([observability/prometheus/prometheus-docker.yml](observability/prometheus/prometheus-docker.yml)).

## Virtual threads and ordering

- **Ingress:** JMS listener concurrency is configurable (`solace.jms.listener.concurrency`, default `4-16`).
- **Per basket:** `BasketSequenceDispatcher` assigns each `basketName` a FIFO queue drained by **one long-lived virtual thread**, so LSEG publishes for that basket stay strictly ordered.
- **Across baskets:** lanes are independent (scalable to many concurrent baskets; still size DB pool, Solace, and LSEG for your peak).

## LSEG EMA

- **Default:** `HttpEmaProxyPublisher` POSTs JSON to `lseg.ema.http.base-url` (WireMock in compose). `RestClient` uses `SimpleClientHttpRequestFactory` for reliable HTTP/1.1 to proxies.
- **Stub:** `lseg.ema.mode=native-stub` (`NativeEmaPublisherStub`) for offline dev.
- **Production:** implement `LsegEmaPublisher` with the official EMA Java API and your firm’s Maven coordinates.

### Non-prod LSEG publish allowlist (no dedicated test env)

When you connect non-production instances to a real EMA path, you can **restrict outbound LSEG publishes** to a fixed set of basket names. **Solace consumption is unchanged**; only the EMA step is gated.

- Enable: `lseg.ema.non-prod-publish.restrict-to-allowlist=true` or env **`LSEG_EMA_NON_PROD_RESTRICT_ALLOWLIST=true`**.
- Baskets: YAML list `lseg.ema.non-prod-publish.allowed-baskets`, and/or comma-separated **`LSEG_EMA_NON_PROD_ALLOWED_BASKETS=BASKET_A,BASKET_B`**.
- **Suffix filter (local-friendly):** when `lseg.ema.non-prod-publish.allowed-basket-name-suffix` is non-blank (env **`LSEG_EMA_NON_PROD_ALLOWED_BASKET_NAME_SUFFIX`**), only basket names **ending with** that suffix (case-sensitive) may publish; the CSV/list allowlist is ignored. Profile **`local`** sets suffix **`test`** by default so names like `PUMP-1test` pass.
- Applies only when the active Spring profile set does **not** include **`prod`**. With profile **`prod`**, every basket may publish (subject to `outbound-publish-enabled` and price threshold).
- If restriction is on, no suffix is set, and the allowlist is **empty**, **no** basket receives an LSEG publish (safe default).
- Skipped baskets get workflow `PUBLISH_FAILED` with an explanatory `detail` and metric `lseg.publish.non_prod_allowlist_skip`.

## Workflow status (shared table)

Table `workflow_status`: `basket_name` PK, `phase`, `detail`, timestamps, `version`.

- **PostgreSQL / H2 (PostgreSQL mode):** `JdbcWorkflowMutationAdapter` uses `INSERT … ON CONFLICT` — one round-trip per transition. Table DDL: [schema.sql](lseg-publisher-service/src/main/resources/schema.sql) (applied on startup for embedded DBs, or when `spring.sql.init.mode=always` in dev/UAT/test).
- **SQL Server** (`jdbc:sqlserver:` URL, or `lseg.persistence.vendor=sqlserver`): same adapter uses **`MERGE`**. DDL: [schema-sqlserver.sql](lseg-publisher-service/src/main/resources/schema-sqlserver.sql) via `application-sqlserver.yml`. Driver: `mssql-jdbc` (already on the classpath). Sample config: [application-sqlserver.yml](lseg-publisher-service/src/main/resources/application-sqlserver.yml).

Phases: `IDLE`, `PUBLISHING_TO_LSEG`, `PUBLISH_OK`, `PUBLISH_FAILED`, `PRICE_THRESHOLD_BREACHED`.

### Price change threshold (optional)

`lseg.price-threshold` compares each incoming price to the **last successfully published** price for that basket (in-memory per process; restart clears the baseline). If the relative move **exceeds** `max-relative-change-percent` (e.g. `1.0` for 1%), `on-breach: BLOCK` skips the LSEG call, sets workflow `PRICE_THRESHOLD_BREACHED` with a detail string, logs a warning, and increments `lseg.publish.price_threshold_breach`. `on-breach: WARN` logs and counts the metric but still publishes. Basis: `LAST` (`lastPrice`) or `MID` (average of bid and ask). Disabled by default (`enabled: false` in `application.yml`).

## REST API

- `GET /api/v1/prices` — latest prices (in-memory cache)
- `GET /api/v1/prices/{basketName}`
- `POST /api/v1/prices/publish` — enqueue manual publish (same per-basket lane as Solace)
- `GET /api/v1/workflow-status` — rows for Angular

## Observability

- Metrics: `/actuator/prometheus` (Solace receive counter, LSEG success/failure, publish latency timer, aggregate queue depth via `LongAdder`, lane count).
- **Low-GC / cardinality:** set `lseg.performance.metrics.publish-latency-histogram=false` (default). Enable `true` only when you need Prometheus histogram buckets.
- Health probes: `/actuator/health/liveness`, `/actuator/health/readiness` (`management.endpoint.health.probes.enabled=true`).

## Production latency and GC-conscious defaults

No codebase is “zero latency” without **your** tuning (Solace prefetch, broker RTT, JDBC pool, LSEG session limits, network, hardware). This project reduces common JVM and app-level overhead:

- **Hot path:** workflow writes use JDBC **upserts** (PostgreSQL `ON CONFLICT` or SQL Server `MERGE`) — no ORM on the message path.
- **Metrics:** backlog gauge reads `LongAdder.sum()` instead of scanning every basket queue.
- **JMS:** JSON extraction uses `Message#getBody(byte[].class)` when the provider supports JMS 2.0, avoiding an extra copy.
- **HTTP EMA proxy:** request body is `byte[]` from `ObjectMapper.writeValueAsBytes` (single JSON buffer).
- **Container image:** [docker/Dockerfile.publisher](docker/Dockerfile.publisher) sets **ZGC**-oriented `JAVA_TOOL_OPTIONS` (`-XX:+UseZGC`, `-XX:-ZUncommit`, `-XX:+AlwaysPreTouch`, `-XX:MaxRAMPercentage=75`). Override per environment after measuring with your load profile.

Further steps for sub-millisecond SLAs: collocate with broker/LSEG, cap fan-out per host, use dedicated hosts, tune `-Xms`/`-Xmx`, and profile with async-profiler or JFR under representative load.

## SonarQube

The POM registers `sonar-maven-plugin` with `sonar.skip=true` by default so normal builds stay quiet. Run analysis when a server/token is configured:

```bash
cd lseg-publisher-service
./mvnw "-Dsonar.skip=false" "-Dsonar.host.url=https://your-sonar.example" "-Dsonar.login=TOKEN" verify sonar:sonar
```

Code is structured to satisfy common Sonar Java rules (no generic `throw new RuntimeException` in the listener, dedicated `BasketIngestException`, logging with exception causes, constants in `WorkflowMessages`, smaller focused types).

## SOLID alignment

- **S:** Ingest (`SolaceBasketPriceListener`), sequencing (`BasketSequenceDispatcher` / `BasketLane`), publication (`PricePublicationService`), workflow writes (`WorkflowMutationPort` implementations), and EMA egress (`LsegEmaPublisher`) are separated.
- **O / L:** New EMA or workflow strategies plug in via interfaces without modifying the dispatcher.
- **I:** Narrow ports — `WorkflowMutationPort`, `LsegEmaPublisher` — instead of fat “god” services.
- **D:** `PricePublicationService` and `WorkflowStatusService` depend on abstractions (`LsegEmaPublisher`, `WorkflowMutationPort`), not concrete infrastructure.

## Tests

```bash
cd lseg-publisher-service
./mvnw test                    # unit tests (excludes @Tag("regression") by default)
./mvnw verify                  # + failsafe *IT (Testcontainers PostgreSQL; needs Docker)
./mvnw -Pregression test       # only @Tag("regression") tests
```

**Solace → app → EMA (optional):** set `RUN_SOLACE_IT=true` and run `mvn verify`. [SolaceBasketTopicToEmaIT](lseg-publisher-service/src/test/java/com/lseg/publisher/it/SolaceBasketTopicToEmaIT.java) publishes **five** JSON baskets to Solace; the full app **consumes** the same destination and calls the EMA HTTP proxy (**WireMock** stubs `POST /ema/v1/publish`; the test expects **five** calls). Profile `solace-topic-ema-it` defaults to **topic** ingress (`SOLACE_JMS_BASKET_PUB_SUB=true` → `solace.jms.basket-consumer-pub-sub`). Use **`SOLACE_JMS_BASKET_PUB_SUB=false`** for a **queue** instead. Set `SOLACE_JMS_HOST`, `SOLACE_JMS_QUEUE` (topic or queue name), VPN, and credentials for firm infra. Production deployments set `solace.jms.basket-consumer-pub-sub` / `SOLACE_JMS_BASKET_PUB_SUB` to match how `solace.jms.queue` is provisioned (topic vs queue).

PowerShell helper: [scripts/regression.ps1](scripts/regression.ps1).

Load generator (REST, simulates fan-out): [scripts/load-prices.ps1](scripts/load-prices.ps1).

### UI (Angular)

```bash
cd lseg-publisher-ui
npm ci
npm run build
npm test                              # interactive Karma (local)
npm run test:ci                       # headless Chrome — same as GitHub Actions
```

## Continuous integration (GitHub Actions)

On **push** and **pull_request** to **`main`** or **`master`**, and on **manual** runs (**Actions → CI → Run workflow**), [.github/workflows/ci.yml](.github/workflows/ci.yml) runs:

| Step | What it does |
|------|----------------|
| **API** | `lseg-publisher-service`: `./mvnw test verify` — unit tests plus Failsafe `*IT` (including [WorkflowAndPriceApiIT](lseg-publisher-service/src/test/java/com/lseg/publisher/it/WorkflowAndPriceApiIT.java) with **Testcontainers** PostgreSQL; the runner provides Docker). |
| **UI** | `lseg-publisher-ui`: `npm ci`, `npm run build`, `npm run test:ci` (Karma + **ChromeHeadless** via [browser-actions/setup-chrome](https://github.com/browser-actions/setup-chrome)). |
| **Compose** | `docker compose config` on [docker-compose.yml](docker-compose.yml) and [docker-compose.sqlserver.yml](docker-compose.sqlserver.yml) to catch invalid YAML / service definitions. |

**Not** run in CI by default: Solace broker integration tests (`RUN_SOLACE_IT` is unset, so [SolaceBasketTopicToEmaIT](lseg-publisher-service/src/test/java/com/lseg/publisher/it/SolaceBasketTopicToEmaIT.java) / [SolaceContinuousBasketPumpToEmaProxyIT](lseg-publisher-service/src/test/java/com/lseg/publisher/it/SolaceContinuousBasketPumpToEmaProxyIT.java) are skipped). Add a scheduled or manual workflow with a Solace service if you want those on every build.

Forks: enable **Actions** in the repo settings if workflows do not run.

## Kubernetes

See [k8s/](k8s/) (namespace, deployment, service, HPA, network policy, example secret). Replace image registry, secrets, and Solace/PostgreSQL endpoints with your platform values.

## Java 25

The build targets **Java 21** (current LTS for this stack). Moving to **Java 25** is a version bump in `pom.xml` and base images once your runtime and Spring Boot support matrix allow it; virtual-thread usage stays the same.

## License

Reference code — apply your corporate license and compliance policies before production use.
