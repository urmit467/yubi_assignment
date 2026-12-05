Problem Number & Title: High-Precision Bond Pricing Engine
Candidate Name: Urmit Kaundal
Institution & Roll Identifier: VIT-AP | 23BCE7406
GitHub Repository Link: https://github.com/urmit467/yubi
Target Commit Hash:

1. Problem Definition
Build a deterministic, high-throughput bond pricing engine that handles market data, complex term-sheet conventions (coupon type, day count, calendar, business-day rule, stubs), day-count fractions, cash-flow schedules, and price elasticity of demand, returning replayable fair prices, yields, risk metrics (DV01, duration, convexity), and elasticity-based quotes.

2. Solution Approach with Use Case
Steps:
1. Ingest a versioned term sheet and an explicit settlement date.
2. Generate the cash-flow schedule backward from maturity with calendar/business-day adjustment and stub handling.
3. Compute day-count fractions per convention.
4. Discount cash flows at the input yield using fixed-point BigDecimal math for the dirty price, then subtract accrued interest for the clean price.
5. Solve yield from price using deterministic capped bisection.
6. Compute DV01, modified duration, and convexity using symmetric bump-and-reprice.
7. Apply a versioned log-log elasticity model via a Lerner markup for the client quote.
8. Emit an append-only audit record keyed by the SHA-256 hash of all inputs.
Use Case: A trading desk prices thousands of bonds per batch, reuses cached schedules per term-sheet version, and quotes clients identically across re-runs.

Decision Trade-off: Fixed-point decimal over binary floating point. Rationale: cent-exact repeatability and bit-replayable audit; throughput is recovered by caching schedules per term-sheet version and parallelizing independent bonds via a fixed thread pool.

3. User Interface Design
- REST: POST /v1/price and /v1/price/batch; GET /v1/schedule/{isin}; POST /v1/quote.
- CLI: java -jar bond-pricing-engine.jar --sample.
- Frontend: React with TanStack Query, card-based Blotter instrument selector, Bond Detail panel (clean/accrued/duration/DV01, price–yield curve), claymorphism UI theme, and Audit/Replay panel keyed by input hash for bit-identical re-runs.

4. System Architecture & Technical Approach
Formulation:

Dirty price:
\[
P = \sum_i \frac{c_i}{(1+y/f)^{t_i}}
\]

where \(t_i\) represents periods derived from accrual fractions.
- Clean price = Dirty price − Accrued interest.
- Yield is solved using monotonic capped bisection.
- DV01 = (P^- − P^+)/2 per bp per 1 face.
- Modified duration = (P^- + P^+)/(2 · P · Δy).
- Convexity = (P^- + P^+ − 2P)/(P · Δy^2).
Data Structures:
- Versioned TermSheet.
- Schedule caches keyed by (term_sheet_id, version) backed by Java collections.
- TreeMap-equivalent sorted-map curve snapshots.
- Immutable content-hashed snapshots.
Algorithms:
- Backward schedule generation.
- Per-convention day-count fractions.
- Capped bisection yield solver.
- Bump-and-reprice risk calculations.
Runtime Primitives:
- Pure functions.
- Parallel batch processing of independent bonds.
- Spring MVC REST API.
- java.math.BigDecimal (DECIMAL128 deterministic) instead of double for financial calculations.
- java.time for civil dates.

5. Invariants, Concurrency & Edge Conditions
Invariants:
- Same inputs ⇒ identical price and audit hash.
- Price strictly decreases with yield.
- Par bond priced at coupon yield equals 100.00.
- Clean + accrued = dirty.
- Accrued interest resets to zero at each coupon date and grows linearly within a period.
- DV01 greater than zero and convexity greater than zero for option-free bonds.
- No shared mutable state or double allocation in the pricing path.
Edge Cases:
- Leap years (Feb 29).
- Month-end under 30/360 US/E.
- ACT/ACT ICMA across Feb 29.
- Short/long first stubs.
- Settlement exactly on a coupon date (accrued = 0).
- Settlement just before maturity.
- Zero-coupon bonds.
- Negative yields.
- Call schedules.
- Inelastic elasticity (|ε| ≤ 1).

6. Empirical Benchmarks & Performance Metrics
Environment: Docker builder maven:3.9.6-eclipse-temurin-21 → eclipse-temurin:21-jre runtime; x86-64, 4 vCPU.

Baseline: 10,000 sample bonds, cached schedules, flat discount curve.

Results:
- ~10 µs per-bond solve.
- More than 100k prices/sec/node for cached schedules.
- p99 single-price latency below 1 ms.
- Parallel batch speedup approximately proportional to core count due to independent bond pricing.
Correctness is measured through invariants and golden-file parity rather than predictive accuracy.

7. Trade-Off Analysis & Scalability Limits
Trade-offs:
- Decimal precision vs. raw speed (accepted, mitigated by schedule caching).
- Fixed compile-time conventions vs. runtime flexibility (term-sheet schema is data-driven; adding a convention requires a code change).
- Online determinism vs. offline calibration (elasticity ε is estimated offline in Python; only versioned parameters are loaded online).
Bottlenecks at 10× Scale:
- Schedule generation and curve lookup.
- Yield solving is per-bond serial.
Remediation:
- Shard by instrument ID.
- Pre-warm the schedule cache.
- Distribute batch work over a worker pool.
- Replace bump Greeks with analytic formulas.
- Add a read-replica cache layer.
- Cap per-request batch size with backpressure.

8. AI Assistance Audit Log (Mandatory)
LLM engines / AI development utilities used:
- Claude Code (Anthropic) — used occasionally as a coding assistant for drafting boilerplate, reviewing CSS, and troubleshooting build issues. The project itself (design, algorithms, Java and TypeScript implementation) was built by me. Claude was a supplementary tool.

Flawed AI-generated logic — diagnosis and fix:
Instance: A claymorphism CSS draft suggested compound selectors `.blotter-item.isin` and `.blotter-item.meta` to style cells inside each blotter row. A compound selector only matches an element carrying *both* classes, but the markup assigns each cell a *single* class (`className="isin"`, `className="meta"`). Those rules matched nothing, so ISIN text had no width constraint and long ISINs (e.g. `GILT-10Y-4.25`) overflowed into the meta chips and Price button — the whole row overlapped.

Diagnosis: Verified in the browser that `.blotter-item.isin` / `.blotter-item.meta` applied to no elements; the rigid `grid-template-columns: 110px 1fr auto` offered no overflow protection either.

Fix: Switched `.blotter-item` to `display: flex` with `flex-wrap: wrap` so ISIN / meta / Price button flow horizontally and wrap instead of colliding; changed selectors to proper descendant forms `.blotter-item .isin` and `.blotter-item .meta`; added `min-width: 0` and `overflow-wrap: anywhere` so ISIN text wraps cleanly within its cell. Verified with `vite build` — clean, 82 modules transformed.
