# High-Precision Bond Pricing Engine

Deterministic, high-throughput bond pricing engine — **backend rewritten in
Spring Boot 3 (Java 21)** — handling market data, complex term-sheet conventions
(coupon type, day count, calendar, business-day rule, stubs), day-count
fractions, cash-flow schedules, and price elasticity of demand.

## Repository layout

```
yubi-challenge-/
├── README.md        # architectural execution flow + run commands
├── SUBMISSION.md    # technical write-up (<= 800 words, required template)
├── Dockerfile       # pinned production container (Maven -> JRE)
├── Makefile         # one-command execution routine
├── pom.xml          # Maven build (Java 21, BigDecimal)
├── src/             # Modular, enterprise-grade codebase
│   ├── main/java/com/yubi/pricing/{...}
│   └── resources/application.properties
├── tests/           # Automated test suite (unit, edge-case, invariant)
│   └── java/com/yubi/pricing/PricingTest.java
├── frontend/        # Vite + React 18 + TanStack Query glassmorphism client
└── python/          # calibrate.py + requirements.txt (offline elasticity calibration)
```

## Architecture (execution flow)

```
Market data feeds / term-sheet versions
        │
        ▼
Curve builder ──► immutable curve snapshot (content-hashed, SHA-256)
        │
Term-sheet service (versioned) ──► schedule generator
        │                                (backward from maturity,
        │                                 calendar adjusted)
        ▼                                ▼
Pricing engine (Spring Boot) ◄─────────┤
                          ┌────────────┼────────────┐
                          ▼            ▼            ▼
                    dirty price   yield solve   risk (DV01, duration, convexity)
                          │            │            │
                          └────► elasticity quote (Lerner, versioned ε)
                                     │
                                     ▼
                            append-only audit log + input hash
                                     │
                                     ▼
                              REST API (Spring MVC) / CLI
```

## Determinism guarantees

* Fixed-point `java.math.BigDecimal` (DECIMAL128) everywhere in the pricing path
  — no `double`, no `Math.pow`, no transcendental functions.
* No wall-clock, RNG, or `Instant.now()` inside the core; settlement/valuation
  date is an explicit input.
* Immutable, content-hashed inputs; every response carries `{engine_ver,
  term_sheet_ver, snapshot_hash, elasticity_ver, input_hash}`.
* Pure functions, no shared mutable state; the batch endpoint prices each bond
  independently (order-independent).
* Sorted-map canonical JSON + SHA-256 for the input hash — no
  `HashMap` iteration-order dependence in outputs.

## One-command execution routine

Build the pinned image and run the end-to-end sample pricing in one command:

```
make run
```

This builds the container (strictly pinned dependencies), compiles the jar
inside it, and prices the sample evaluation bond set, printing clean/dirty
price, accrued interest, yield, duration/convexity/DV01, and the full audit
record.

```
make build   # build the pinned production image only
make test    # run the automated invariant / edge-case test suite
make shell   # drop into a container shell for inspection
```

## Dependency pinning

Every dependency in `pom.xml` is pinned via the Spring Boot Bill of
Materials (`spring-boot-starter-parent 3.3.0`), and the Docker images are pinned
by digest-friendly tags (`maven:3.9.6-eclipse-temurin-21` builder →
`eclipse-temurin:21-jre` runtime). This makes `docker build` reproducible.

## REST API

| Endpoint | Method | Body / Params | Returns |
|----------|--------|---------------|---------|
| `/v1/price` | POST | `{isin, settle, yield}` | clean/dirty price, accrued, yield, mod_duration, convexity, dv01, audit |
| `/v1/price/batch` | POST | `[{...}, ...]` | list of price responses (parallel) |
| `/v1/schedule/{isin}` | GET | path isin | cash-flow schedule |
| `/v1/quote` | POST | `{isin, fair_value, epsilon, min_edge}` | Lerner quote |

All monetary values are returned as strings (exact decimal) to avoid binary
floating-point rounding at the API boundary.

## CLI

```
java -jar bond-pricing-engine.jar --sample     # price sample set, print JSON lines
java -jar bond-pricing-engine.jar               # start REST API on :8080
```

## Glassmorphism React frontend (`frontend/`)

A Vite + React 18 + TypeScript + TanStack Query client. Dev server proxies
`/v1` to `http://localhost:8080`, so start the backend first, then:

```
cd frontend && npm install && npm run dev   # → http://localhost:5173
```

## Offline elasticity calibration (`python/`)

`python/calibrate.py` estimates demand elasticity ε per (issuer, tenor, rating)
segment from historical `(price, qty)` observations via `ln Q = α + ε ln P`.
The online engine only *evaluates* the versioned parameters, so it stays fully
deterministic; calibration itself is offline.
