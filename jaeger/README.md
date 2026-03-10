# Distributed Tracing with Jaeger

This demo mirrors the **Zipkin demo** at the root of this repository, but uses
**[Jaeger](https://www.jaegertracing.io/)** as the tracing backend.  Side-by-side
comparison is the fastest way to understand what each backend offers and how
little code you need to change to switch between them.

---

## What is Jaeger?

Jaeger is an open-source, end-to-end distributed tracing system originally
developed at Uber Technologies.  It helps you:

- **Monitor** and **troubleshoot** transactions in complex, microservice-based
  architectures.
- **Understand** service dependencies and where latency originates.
- **Visualise** the full call graph of a single request across every service it
  touches.

Jaeger is part of the **Cloud Native Computing Foundation (CNCF)** ecosystem and
has become one of the most widely adopted tracing backends.

---

## Jaeger vs Zipkin – key differences

| Feature | Zipkin | Jaeger |
|---|---|---|
| Origin | Twitter | Uber |
| CNCF project | No | Yes |
| Native OTLP support | No | Yes (since v1.35) |
| Default UI port | 9411 | 16686 |
| Wire format | Zipkin JSON / Thrift | OTLP (gRPC or HTTP) |
| Scalable storage | Limited | Cassandra, Elasticsearch, etc. |

> **Learning takeaway**: the Spring Boot application code is *identical* between
> the two demos.  Only the Maven dependency (`opentelemetry-exporter-otlp` instead
> of `opentelemetry-exporter-zipkin`) and the `application.yml` property
> (`management.otlp.tracing.endpoint` instead of
> `management.zipkin.tracing.endpoint`) differ.

---

## Architecture

```
 ┌─────────────────────────────────────────────────┐
 │  HTTP GET /a                                    │
 │        │                                        │
 │  ┌─────▼──────┐   HTTP REST   ┌─────────────┐  │
 │  │  Service A  ├─────────────►│  Service B  │  │
 │  └─────────────┘              └──────┬──────┘  │
 │                                      │          │
 │                               RSocket TCP       │
 │                                      │          │
 │                               ┌──────▼──────┐  │
 │                               │  Service C  │  │
 │                               └─────────────┘  │
 │                                                 │
 │  Each service exports OpenTelemetry spans via   │
 │  OTLP/HTTP  ──►  Jaeger (port 4318)             │
 └─────────────────────────────────────────────────┘
```

| Service | Role | Port | Outbound call |
|---|---|---|---|
| service-a | HTTP entry point | 8081 | → service-b via HTTP REST |
| service-b | HTTP + RSocket client | 8082 | → service-c via RSocket TCP |
| service-c | RSocket server | 8083 (HTTP), 7000 (RSocket) | — |
| Jaeger | Tracing backend + UI | 16686 (UI), 4318 (OTLP HTTP) | — |

---

## How the trace propagates

1. A client calls `GET http://localhost:8081/a`.
2. **Service A** receives the request — Spring Boot auto-creates a **root span**.
   The `traceId` is injected into the HTTP response headers (`traceparent`).
3. Service A calls **Service B** via `RestTemplate`.  Spring Boot automatically
   propagates the trace context in the outgoing HTTP headers.
4. **Service B** receives the call — a **child span** is created automatically,
   linked to the same `traceId`.
5. Service B calls **Service C** via RSocket TCP.  A `Observation` wraps the
   RSocket call so the trace context is propagated manually.
6. **Service C** receives the RSocket message and creates another child span.
7. Every service sends its span data to Jaeger via **OTLP/HTTP** on port **4318**.

---

## Key configuration differences vs the Zipkin demo

### Maven dependency

```xml
<!-- Zipkin demo used: -->
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-exporter-zipkin</artifactId>
</dependency>

<!-- Jaeger demo uses: -->
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-exporter-otlp</artifactId>
</dependency>
```

### application.yml

```yaml
# Zipkin demo used:
management:
  zipkin:
    tracing:
      endpoint: http://localhost:9411/api/v2/spans

# Jaeger demo uses:
management:
  otlp:
    tracing:
      endpoint: http://localhost:4318/v1/traces
```

That's it — **two lines changed per service** to switch backends.

---

## How to run

### Prerequisites

- Docker & Docker Compose

### Start everything

```bash
# From the jaeger/ directory
docker-compose up --build
```

This starts:
- `jaeger` — Jaeger all-in-one (UI + OTLP receiver)
- `service-a` — listens on port 8081
- `service-b` — listens on port 8082
- `service-c` — listens on port 8083 and 7000 (RSocket)

### Send a request

```bash
curl http://localhost:8081/a
```

Or open `requests.http` in IntelliJ IDEA / VS Code REST Client.

### View traces in Jaeger UI

Open **http://localhost:16686** in your browser.

1. Select a service from the left dropdown (e.g. `service-a`).
2. Click **Find Traces**.
3. Click on a trace to see the full span waterfall — you will see spans from
   service-a → service-b → service-c, all linked by the same `traceId`.

### Stop everything

```bash
docker-compose down
```

---

## What to observe in the Jaeger UI

- **Trace timeline**: the waterfall view shows how long each span took and how
  they are nested (parent → child).
- **Tags & Logs**: each span carries tags such as `http.method`, `http.url`,
  `net.peer.name`, and the custom `traceId` logged by each service.
- **Service graph** (Jaeger ≥ 1.24): navigate to *System Architecture* to see an
  auto-generated dependency graph between your services.
- **Trace ID consistency**: the `traceId` printed in each service's log output
  matches the trace ID shown in the Jaeger UI, confirming end-to-end propagation.

---

## Project structure

```
jaeger/
├── docker-compose.yml       # Jaeger + three services
├── pom.xml                  # Maven parent POM
├── requests.http            # Quick API test
├── README.md                # This file
├── service-a/               # HTTP REST entry point
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/org/adi/
│       │   ├── ServiceAApplication.java
│       │   ├── AController.java
│       │   ├── TraceResponse.java
│       │   └── GlobalExceptionHandler.java
│       └── resources/
│           └── application.yml
├── service-b/               # Calls service-c over RSocket
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/org/adi/
│       │   ├── ServiceBApplication.java
│       │   ├── BController.java
│       │   ├── RSocketConfig.java
│       │   ├── TraceResponse.java
│       │   └── GlobalExceptionHandler.java
│       └── resources/
│           └── application.yml
└── service-c/               # RSocket server (leaf service)
    ├── Dockerfile
    ├── pom.xml
    └── src/main/
        ├── java/org/adi/
        │   ├── ServiceCApplication.java
        │   ├── CController.java
        │   └── TraceResponse.java
        └── resources/
            └── application.yml
```
