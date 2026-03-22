# LSEG Publisher — architecture and diagrams

This document complements the root [README](../README.md) with diagrams requested for design reviews.

Diagrams use **PlantUML** (`@startuml` … `@enduml`). Preview with the [PlantUML](https://plantuml.com/) IntelliJ/VS Code extension, or paste into [plantuml.com](https://www.plantuml.com/plantuml/), [Kroki](https://kroki.io/), or Confluence PlantUML macros.

## High-level architecture

```plantuml
@startuml
left to right direction
skinparam packageStyle rectangle

package "Ingress" {
  rectangle "Solace partitioned queue\n(JSON Text/Bytes or Protobuf Bytes)" as S
  rectangle "REST /api/v1/prices\n(JSON)" as R
}

package "Spring Boot publisher" {
  rectangle "JMS listener\n(lseg.messaging.basket-payload-format)" as JMSL
  rectangle "BasketSequenceDispatcher" as D
  rectangle "Virtual thread per basket lane" as V
  rectangle "PricePublicationService" as P
  rectangle "Price cache" as C
  rectangle "WorkflowStatusService +\nDB + optional topic broadcast" as W
}

package "Egress" {
  rectangle "LsegEmaPublisher\n(http-proxy | stub | EMA NI)" as E
  note right of E
    **lseg.ema.outbound-publish-enabled**
    when false: no HTTP / no EMA submit
    (kill-switch / non-prod)
  end note
  rectangle "LSEG RTDS / platform" as LSEG
}

package "Optional" {
  rectangle "Solace topic\nlseg/workflow/status/v1\n(lseg.workflow.status.broadcast-enabled)" as WT
}

rectangle "Angular UI" as UI
database "PostgreSQL / SQL Server\nworkflow_status" as DB

S --> JMSL
R --> D
JMSL --> D
D --> V
V --> P
P --> W
P --> E
E --> LSEG
D --> C
W --> DB
W ..> WT : optional\nfan-out
UI --> R
UI --> W
@enduml
```

## Sequence — one basket price message

```plantuml
@startuml
participant "Solace queue" as Sol
participant "JmsListener" as L
participant "BasketSequenceDispatcher" as D
participant "Virtual thread lane (per basket)" as VT
participant "PricePublicationService" as Pub
participant "WorkflowStatusService" as WF
database "SQL DB" as DB
participant "LsegEmaPublisher" as EMA

Sol -> L: Basket payload\n(JSON UTF-8 **or** protobuf bytes;\n**auto**: JMS prop **LsegPayloadFormat**)
L -> D: enqueue(BasketPriceMessage)
D -> VT: queue FIFO
VT -> Pub: publishInOrder(msg)
Pub -> WF: markPublishingStart(basket)
WF -> DB: upsert workflow_status
Pub -> EMA: publish(msg)

alt lseg.ema.outbound-publish-enabled = true
  EMA -> LSEG: HTTP / EMA submit
else outbound disabled
  EMA -> EMA: no-op (stub / skip)
end

alt success
  Pub -> WF: markSuccess(basket)
else failure
  Pub -> WF: markFailure(basket, reason)
end

WF -> DB: upsert
opt lseg.workflow.status.broadcast-enabled
  WF -> Sol: topic snapshot (async)
end
@enduml
```

## Deployment (Kubernetes-style)

```plantuml
@startuml
top to bottom direction
skinparam packageStyle rectangle

package "cluster" {
  rectangle "Ingress / API gateway" as ING
  rectangle "Deployment lseg-publisher" as PUB
  rectangle "Deployment Angular UI" as UIDEPL
  rectangle "Service publisher:8080" as SVC1
  rectangle "Service ui:80" as SVC2
  rectangle "HPA CPU 70%" as HPA
}

package "Data" {
  database "PostgreSQL / SQL Server" as PG
  rectangle "Solace broker\n(queue + optional topics)" as SOL
}

package "Observability" {
  rectangle "Prometheus" as PROM
  rectangle "Grafana" as GRAF
}

ING --> UIDEPL
ING --> PUB
UIDEPL --> SVC2
PUB --> SVC1
PUB --> PG
PUB --> SOL
HPA --> PUB
PROM --> PUB
GRAF --> PROM
@enduml
```

## Network boundaries

```plantuml
@startuml
left to right direction
skinparam packageStyle rectangle

package "DMZ" {
  rectangle "Users / browsers" as U
}

package "K8s namespace lseg-publisher" {
  rectangle "UI pods" as UI
  rectangle "Publisher pods :8080" as API
}

package "Messaging" {
  rectangle "Solace SMF/JMS :55555" as SOL
}

package "DataNet" {
  database "PostgreSQL / SQL Server" as PG
}

package "MarketData" {
  rectangle "LSEG / EMA endpoint" as LSEG
}

package "OpsNet" {
  rectangle "Prometheus scrape" as PROM
}

U -[#Blue]-> UI : HTTPS
UI -[#Blue]-> API : HTTPS /api
API -[#DarkGreen]-> SOL : TCP
API -[#DarkGreen]-> PG : TCP
API -[#DarkOrange]-> LSEG : HTTPS/TCP\n(gated by **outbound-publish-enabled**)
PROM -[#Purple]-> API : HTTP /actuator/prometheus
@enduml
```

## Ordering and scale model

- **Per-basket sequence:** each `basketName` gets a dedicated `LinkedBlockingQueue` drained by **one long-lived virtual thread**, so publishes to LSEG for that basket stay strictly FIFO.
- **Across baskets:** lanes are independent; with 10k active baskets you have up to 10k virtual threads (cheap on Java 21+) but you must still size **JDBC pool**, **Solace consumer concurrency**, and **LSEG throughput** for peak fan-out.
- **Shared workflow table:** `workflow_status.version` enables optimistic locking; concurrent updates from other services trigger a short retry loop in `WorkflowStatusService`.
- **EMA outbound:** `lseg.ema.outbound-publish-enabled` (env `LSEG_EMA_OUTBOUND_PUBLISH_ENABLED`) must be **true** in production for real prices; when **false**, the active `LsegEmaPublisher` skips outbound calls (HTTP or EMA `submit`).
- **Workflow fan-out:** optional Solace **topic** (`lseg.workflow.status.*`) after DB mutation when `lseg.workflow.status.broadcast-enabled=true`; **read-mode** `db` vs `cache` controls whether `GET /api/v1/workflow-status` hits SQL or a local snapshot.

## Solace payload: JSON vs Protocol Buffers

- **Default:** UTF-8 **JSON** in `TextMessage` or `BytesMessage` (`lseg.messaging.basket-payload-format=json`).
- **High volume:** binary **protobuf** schema [`basket_price.proto`](../lseg-publisher-service/src/main/proto/basket_price.proto), **`BytesMessage` only**, `lseg.messaging.basket-payload-format=protobuf`.
- **Mixed producers:** `basket-payload-format=auto` and set JMS string property **`LsegPayloadFormat`** to `json` or `protobuf` per message; if missing, `lseg.messaging.auto-fallback` applies.
- **REST** `/api/v1/prices` remains **JSON** for the UI.

## Native EMA SDK

Replace `HttpEmaProxyPublisher` with a class that delegates to the official EMA Java API once your firm’s Maven repository and connection parameters are available. Keep the `LsegEmaPublisher` interface so tests and WireMock-based local flows stay stable.
