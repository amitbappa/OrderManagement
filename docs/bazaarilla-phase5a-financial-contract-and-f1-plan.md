# Bazaarilla Phase 5A — Financial contract and F1 correction plan

20 October 2026. **Design/preparation only. No implementation is authorized by this report.**

**Recommended direction:** reuse the existing delivery-economics hook in both Rider completion paths, inside the completion transaction and consistent locks. Preserve gross earnings as a projection and net delivery payables as liabilities. Do not post the fallback BASE earning in addition to the economics hook. Do not backfill completed orders.

**CONDITIONAL GO to seek approval for a backend-only Phase 5B**, subject to the explicit technical choices in section 10. **NO-GO for executing changes now or launching the pilot.** Commercial rates, custody, refund/payout policies and legal confirmations remain unresolved; existing seeded settings are not approvals.

This continues the [pilot gap assessment](bazaarilla-pilot-launch-readiness-gap-assessment.md), focusing on F1 and its financial dependencies. Completed discovery investigations were not repeated.

## 1. Review boundary and current state

Source hashes match the pilot assessment's source baseline. Current branches/HEADs remain:

| Repository | Branch / HEAD |
|---|---|
| Backend | `feature/global-food-discovery-phase1` / `921fc1c2e8f81c4e7db94f776489af2341bc3e75` |
| Admin | `master` / `826c126c1414936b01e658477118d49e7b66511d` |
| Rider | `feature/e2f-u1-delivery-economics` / `d1cc4dc6781a3c55db0006bd129f0ffe82a90ce8` |
| Customer Android | `feature/e2f-u1-delivery-economics` / `7e86c936e05e0454c34c20bbf728653e2374e7cb` |

Incoming backend/Customer changes are preserved; Admin/Rider checkouts are clean. Working source, rather than HEAD alone, is the implementation evidence.

No database, customer session, emulator, provider or operational API was accessed in this phase. No tests/builds ran. No service, configuration, commission, fee, classification or migration changed. Discovery was not activated; its latest preceding capability check was **404 DISCOVERY_NOT_ENABLED** in the pilot assessment. Runtime state was not retested here. The only repository addition is this document.

## 2. Financial operating decision register — DRAFT

All proposed pilot rules below require human approval. The candidate boundary is **Food, INR, platform-managed delivery, prepaid Online**. It is not final business authorization. “Legal confirmation” identifies a question for qualified review, not a conclusion about a law, rate or obligation.

| ID / subject | Current implemented rule | Proposed minimum-pilot rule | Required Business/Finance decision | Required legal/compliance confirmation | Enforcement / implementation gap |
|---|---|---|---|---|---|
| D01 — Scope | Food/Market exist; checkout generally offers Razorpay and COD; final delivery capture disallows seller/third-party COD | Food + INR + one approved PLATFORM provider + prepaid Razorpay only | Approve merchants, service area, operating window, participant/order/amount limits and exclusions | Confirm customer/merchant terms and disclosures for that scope | Scope is not presently enforced by a comprehensive pilot allowlist; hiding discovery is not a checkout stop. [Checkout][checkout], [capture][capture] |
| D02 — Actual Razorpay collection account | One configured backend key pair creates provider orders; Android uses the returned public key. No seller split/transfer instruction in the inspected adapter | Use only the verified Bazaarilla-approved account as collection endpoint; identify its actual beneficiary before real money | Supply securely the account/legal owner reference, receiving-bank beneficiary, approved currency and reconciliation owner | Confirm the permitted principal/agent/custody arrangement and provider account approval | **Actual account owner, account reference and bank beneficiary are UNVERIFIED.** A key prefix does not identify them. No dashboard/provider/account call made. [Adapter][provider], [payment initialization][payment] |
| D03 — Seller merchandise entitlement | Discounted merchandise M plus any platform-funded promotion contribution P; seller-funded discounts reduce entitlement | Preserve this explicit formula; prefer no promotions initially if approved | Confirm which items/options and funded discounts belong in M/P and seller statement | Confirm merchant agreement treatment | Existing ledger/calculator reusable; F2 must preserve component ownership. [Calculator][seller-calc], [seller entries][seller-life] |
| D04 — Commission | Enabled store rate r; commission C = round((M+P) × r/100, 2), snapshotted at checkout | Preserve calculation base; use individually approved store rates, not a seeded rate | Sign off rate, base, rounding, promotion treatment and effective date; no numeric rate proposed as commercial approval | Confirm deductions/commission terms and any related tax documentation | No F1 rate change. Seller configuration lacks full actor/reason/history controls noted in the assessment. [Calculator][seller-calc], [configuration][settlement-config] |
| D05 — Customer platform fee | Global fixed/percentage fee, or existing handling-fee compatibility; added to customer payable and snapshotted | Explicitly disclosed approved platform-owned component; keep separate from seller/rider earnings | Approve amount/base, beneficiary, refundability and provider-fee funding | Confirm disclosure and applicable tax/document treatment | Snapshot is not a complete cash/revenue ledger; F4 recognition/reconciliation needed. [Calculation][financial] |
| D06 — Customer delivery fee | D from store/free-delivery rules; owner/provider/beneficiary snapshotted. PLATFORM removes seller delivery credit | Bazaarilla holds collected delivery funds and owes the approved Rider net pay; separately records margin/subsidy | Confirm custody, beneficiary meaning and whether any amount is retained | Confirm delivery/collection contractual responsibilities | `paymentCollector`/beneficiary metadata does not route bank funds. [Capture][capture], [adapter][provider] |
| D07 — Rider base/gross pay | Current snapshots store provider base pay G. Modern path incorrectly posts global fallback; legacy path uses economics. Seeded provider/global defaults are not approved rates | Pay the approved snapshotted G for a completed eligible delivery; avoid recomputing current settings | Approve G, qualifying completion, cancellations/returns, tips/incentives and effective changes | Confirm Rider engagement/remuneration terms | F1 fixes posting path. `LEGACY_V1` exception in section 5 needs explicit acknowledgement. [Economics][economics], [fallback][base] |
| D08 — Rider service fee | Fixed or percentage-of-customer-delivery-fee policy; Rider deduction Fᵣ capped at gross | Prefer NONE for the first pilot **if approved**; retain existing fee behavior in regression tests | Approve whether a fee exists, its base, cap, payer, disclosure and refund handling | Confirm permissibility/disclosure of deductions for the actual Rider arrangement | F1 preserves G and Fᵣ; it must not invent a fee or add a second net earning. [Capture][capture] |
| D09 — Rider net payable | Snapshot Nᵣ = G − Fᵣ; `rider_earnings.BASE` is gross, delivery settlement is net. Rider UI reads gross/legacy payout history | One authoritative net liability, with gross and deductions shown separately; do not sum both representations as debt | Approve canonical statement/balance source and net/gross vocabulary | Confirm statements and payout evidence requirements | F3 connects Admin/Rider views and payout source. [Economics][economics], [Rider summary][rider-summary] |
| D10 — Delivery subsidy/margin | Subsidy = max(external gross entitlements − D, 0); margin = max(D + subsidy − external gross, 0) | Explicit approved platform-funded subsidy; never finance it by an undeclared seller/Rider deduction | Approve budget/cap, funding owner and review/stop process | Confirm commercial presentation where relevant | Subsidy exists in snapshot, not a new delivered subsidy ledger component; F4 must reconcile it. [Capture][capture] |
| D11 — Seller hold | Per-order hold-days snapshot; seller availability requires DELIVERED and Payment SUCCESS; maturity job releases pending entries | Preserve those conditions; use approved hold days per merchant | Choose duration, refund reserve and effective policy | Confirm settlement timing in merchant agreement | Hold is implemented; no actual duration is approved by this report. [Eligibility][seller-eligibility] |
| D12 — Seller payout schedule | Manual READY → PROCESSING → PAID batches; no automatic banking or schedule in this flow | Fixed Finance-approved payout cycle after hold, complete ledger and bank reconciliation | Choose cadence/cut-off/timezone, payee verification, reviewer and reference retention | Confirm payout/custody terms | Existing API/UI reusable; actual transfer remains external. [Payout service][payout] |
| D13 — Rider payout schedule | New delivery entries have PENDING/APPROVED/PROCESSING/PAID; Rider app reads a separate legacy payout table | Fixed approved cycle using canonical net balances and verified external transfer evidence | Choose cadence, pending disputes, reserve if any and responsible operator | Confirm remuneration/payment terms | No implemented bridge closes both representations; F3. [Delivery transition][delivery-transition], [Rider summary][rider-summary] |
| D14 — Merchandise/promotion/commission refunds | Partial refunds calculate merchandise, platform-promotion and commission reversals; full refunds can create seller debt/release batches | Reverse only the actual responsible party's entitlement; preserve component and promotion funding history | Approve returns/partial quantities, seller fault vs platform goodwill, commission reversals | Confirm customer refund terms and required documents | F2 component contract and F5 in-flight payout protection must agree. [Partial refund][partial], [seller refund lifecycle][seller-refunds] |
| D15 — Delivery refund | Delivery responsibility snapshot exists, but partial refund also debits seller unconditionally; responsibility adjustment is not automatically netted into all balances | For pilot PLATFORM responsibility, do not debit seller for a platform-owned delivery-fee refund; decide completed Rider entitlement explicitly | Approve who bears each delivery refund and whether completed Rider pay remains earned | Confirm customer/Rider/provider contract treatment | F2/F4 correction required; no blanket “refund everything from seller” rule approved. [Partial refund][partial], [delivery reversals][delivery-refund] |
| D16 — Tax/platform-fee refunds | Refund components exist; generic tax is not credited as seller profit; no statutory invoice system demonstrated | Explicitly reverse/refund the appropriate liability/fee owner under approved policy | Decide refundable components, tax adjustments and platform fee treatment | Qualified confirmation of required refund/credit documents and remittance effects | Generic component fields do not establish compliance or a complete liability ledger. [Partial refund][partial], [tax calculation][financial] |
| D17 — Negative balances/recovery | Seller AVAILABLE debits can offset future credits; payout creation requires positive signed available total. No automatic debt collection shown | Carry disclosed debt separately; block overpayment; no automatic bank debit or unrelated Rider/seller deduction | Approve offsets, reserves, limits, disputes and recovery owner | Confirm permitted contractual set-off/recovery | F2/F3/F5 must expose correct negative balances; do not hide them by financial clamping. [Payout][payout], [seller refund lifecycle][seller-refunds] |
| D18 — External payout UNKNOWN | Local PROCESSING does not prove transfer outcome; a refund can fail/release an included batch | Freeze/reserve funds until the external outcome is established; never retry/release solely on timeout | Define sent/unknown/confirmed/failed evidence, operator authority and refund interaction | Confirm transfer/custody responsibilities and evidence retention | F5 needs an approved guard/state design; no UNKNOWN state is assumed to exist. [Payout][payout], [refund release][seller-refunds] |
| D19 — COD custody/remittance | Platform-only final checkout; Admin confirms after shipment; separate Rider cash collection. Remittance/payout views are not closed together | Exclude from initial pilot. If added later, keep cash custody distinct from Rider earnings and require receipt/remittance reconciliation | Approve collector, deposit deadlines, shortages, double-collection prevention and manual customer refunds | Confirm cash handling/refund responsibilities | Current preview exposes COD broadly; scope enforcement and F3 cash closure needed before inclusion. [Capture][capture], [COD service][cod], [cash record][cash] |
| D20 — Tax, invoice issuer and compliance | Global generic tax/receipt snapshots; seller tax credit zero. Admin explicitly labels it a non-statutory receipt | Use the applicable approved invoicing/tax process; do not label the generic receipt a statutory invoice | Identify invoice issuer, each liability owner, rates/bases, reporting and remittance operator | **UNRESOLVED:** professional review of applicable tax, invoicing, marketplace, payments/custody and record obligations | May require work beyond F1; cannot resolve by choosing a zero setting. [Financial calculation][financial], [Admin wording][tax-ui] |
| D21 — Provider charges/payee reconciliation | Collection/refund adapter and manual payout refs exist; a full provider-fee/bank-liability reconciliation is not demonstrated | Reconcile actual provider charges, refunds, bank credits and seller/Rider liabilities separately | Approve who bears provider charges, verified payee register and daily exception review | Confirm provider/merchant agreements and records | Delivery margin is not after-all-costs profit; F4 and external Finance controls needed. [Adapter][provider], [payout][payout] |

**Register status: OPEN.** No actual account beneficiary, commercial rate, hold duration, payout cadence, refund allocation or legal position was approved in this task. Recording an existing formula is not endorsement of its commercial terms.

## 3. F1 root cause and exact call paths

### Current modern path

1. Rider UI reaches **DELIVERY_CONFIRMATION**, then calls action `deliver` ([Rider UI][rider-ui], [API][rider-api]).
2. **POST /api/rider/deliveries/{id}/deliver** enters `RiderDeliveryController.deliver` → `DeliveryAssignmentService.deliver` ([controller][controller]).
3. At `DeliveryAssignmentService.java:329`, DELIVERY_CONFIRMATION dispatches to **operationalAction(..., "deliver", ...)**, retaining expected version, idempotency key/proof.
4. The method scopes the Rider/assignment, checks replay/PIN/version/state, calls ShipmentService, persists assignment DELIVERED/history/action key and releases Rider availability status.
5. At **line 416 it calls recordBaseEarning(saved)** only. That writes global fallback pay, guarded by `NOT EXISTS`, instead of reading the order's financial snapshot.

### Current legacy path

The same public deliver endpoint, from an accepted legacy completion state, enters `transition(... OUT_FOR_DELIVERY → DELIVERED)`. The method also permits its documented ARRIVED_CUSTOMER compatibility state. After shipment/assignment/history and Rider release, **line 513 calls `deliveryEconomics.onDelivered(saved)` and falls back only when that method returns false**. [Dispatch][dispatch], [legacy transition][legacy], [fallback][base].

**Confirmed defect:** the modern successful completion can have a BASE earning but no delivery payable/platform-margin/service-fee rows, or the wrong gross amount/recipient entitlement. It is not repaired by seller settlement eligibility. There is currently only one runtime `deliveryEconomics.onDelivered` caller, in the legacy branch; the modern branch must join that existing accounting flow.

### Shipment and seller effects that must remain intact

`ShipmentService.deliverByRider` joins the completion transaction, locks/checks the order, rejects non-SHIPPED orders and uncollected COD, marks shipment/order delivered, appends order history, invokes **SellerSettlementLifecycleService.onDelivered** and records existing notification effects. Seller entries already created at checkout become AVAILABLE only when paid and hold is satisfied; otherwise they remain PENDING. F1 must not call this seller hook again independently. [Shipment][shipment], [seller eligibility][seller-eligibility].

### What the correct economics hook already does

- Uses stored financial amounts and order provider/recipient snapshots for current **E2F_U1_V1** orders.
- For recipient RIDER and positive gross: writes one informational **rider_earnings / BASE** gross row if absent.
- For RIDER or DELIVERY_PROVIDER: writes **DELIVERY_PAYABLE**, gross/fee/net, status **PENDING**, including a legitimate zero-net row.
- Writes positive **PLATFORM_DELIVERY_REVENUE** and **PLATFORM_SERVICE_FEE** rows, also PENDING, when applicable.
- Does not create a second delivery payable for a normal SELLER recipient; seller delivery entitlement is in the seller ledger.
- Returns **true** even when a valid snapshot yields no BASE row or no recipient payable. Zero entitlement and seller entitlement must not trigger fallback.

Source: [onDelivered][economics] and [settlement writer][writer]. No new financial component, payout transfer or new rate is needed to fix F1.

## 4. Replay, concurrency and duplicate-accounting protections

| Existing mechanism | Verified scope / limitation | Required F1 treatment |
|---|---|---|
| Assignment PESSIMISTIC_WRITE repositories | Scoped active-row lock and general ID-row lock exist | Reuse them; serialize successful completion and its BASE insert for the same assignment. [Repository][assignment-locks] |
| Assignment @Version and terminal active flag | DELIVERED becomes inactive; expected versions checked | Recheck under fresh locked state. Do not turn stale/new requests into extra posting opportunities. [Entity][assignment-entity] |
| Modern action key | Unique **(rider_id, idempotency_key)**; replay lookup occurs before PIN/main lock | Preserve identity/action scoping; recheck legitimate completion replay after waiting where needed. Do not treat a key used on another assignment/action as proof of completion. Existing lookup alone does not prove exactly-once finance. [Replay][replay], [key schema][action-schema] |
| Public deliver replay after completion | DELIVERED no longer dispatches modern; legacy path returns current state before re-running completion hooks | Preserve a no-write replay; **do not use Retry/replay to backfill old completed orders**. [Dispatch][dispatch], [legacy][legacy] |
| Delivery settlement unique idempotency key | `DELIVERY:<assignment>:PAYABLE`, `:PLATFORM_REVENUE`, `:PLATFORM_SERVICE_FEE`; insert ON CONFLICT DO NOTHING | Retain exact keys and assignment identity; no new random keys. [Writer][writer], [V25 schema][settlement-schema] |
| BASE `INSERT ... WHERE NOT EXISTS` | Sequential replay protection only; **no unique (assignment, BASE) constraint in V1–V28** | Completion transaction locks are essential. Do not claim the BASE SQL independently prevents concurrent inserts. [BASE schema][earning-schema], [economics][economics] |
| PIN verification REQUIRES_NEW | Locks assignment in a separate transaction; attempt/success audit commits independently | Keep verification **before taking outer completion order/assignment locks**; otherwise the nested verifier may wait on its own outer transaction. PIN audit is not a financial posting. [PIN service][pin] |
| Transaction participation | Shipment/seller hook/economics JDBC join outer completion transaction | Accounting failure must roll back completion and associated business writes. No asynchronous/after-commit financial posting or catch-and-continue. PIN audit may remain by design |

**Lock-order issue:** modern completion currently takes the assignment lock before ShipmentService takes the order lock; legacy completion/Admin override paths take order before assignment. This is a source-level inversion risk, not a newly reproduced deadlock. A one-line hook addition does not establish safe mixed-operation concurrency. [Modern][modern], [legacy][legacy], [Admin override][override].

Recommended finality order after PIN verification: **Order → assignment (including repository join locks) → existing shipment/payment/seller locks**. Apply the order-before-assignment step narrowly to modern completion; retain the existing legacy order-first path. Do not restructure all delivery actions. Prove actual Hibernate/PostgreSQL locking and fresh entity state with independent connections; add a narrow refresh if tests demonstrate a first-level-cache stale entity. Do not assume a query returning an already-managed entity refreshed its financial/state view.

The exact guarantee proposed is **one committed financial posting set through the supported completion APIs**. A losing concurrent request may return existing state or a contract-appropriate 4xx after another request wins; it must not produce duplicate money, unhandled uniqueness 500s or an unbounded lock wait. `onDelivered` called concurrently outside that gate is not presently a standalone exactly-once API and must not become a new worker/public entry point.

## 5. Minimal F1 implementation design — proposed, not executed

### 5.1 Change the completion wiring, not the pay model

Create one small private completion-accounting helper in **DeliveryAssignmentService**, called at the existing successful DELIVERED points of **both** modern and legacy paths, after assignment persistence and within the outer transaction. The helper invokes the existing economics service **once**. Replace the modern unconditional `recordBaseEarning` call; do not append a second hook beside it. Keep shipment/seller transitions, DTOs, routes, PIN/location/ownership guards and provider selection intact.

Conceptual sequence, not code applied to the project:

```text
authorize/scoped read → legitimate replay check → existing PIN verification
→ order/assignment finality locks and fresh version/state checks
→ existing shipment delivery + seller eligibility
→ persist assignment/history/action key and existing Rider release
→ one shared accounting helper → commit → existing response
```

Gross BASE and net payable intentionally describe the **same** economic entitlement in different views. Never add them together as two debts; never insert a second BASE equal to net. The fee is represented by the payable fee/net fields and platform service-fee row, not an invented extra deduction row in F1.

### 5.2 Snapshot/fallback boundary — explicit approval required

There are three different cases; conflating them would create a new pay policy:

1. **Current E2F_U1_V1 snapshot:** use stored amounts/currency and selected provider/recipient. Changing current store/provider configuration must not reprice it. A valid zero amount is valid data, not a reason to use global pay.
2. **Explicit LEGACY_V1 snapshot:** existing economics compatibility can read current base pay from the snapshotted provider when stored Rider gross is zero, and can substitute gross for legacy zero net. This is **not fully immutable monetary pricing**. Preserve/characterize it only with explicit approval for remaining in-flight legacy orders; do not silently replace it with a guessed historical amount or global default. Finance may instead require separate legacy reconciliation.
3. **Missing required snapshot/table or failed lookup:** `onDelivered` currently returns false for missing snapshot/schema; its `schemaAvailable` helper also catches DataAccessException. The legacy caller then attempts generic fallback. A missing authoritative current snapshot is not evidence of legitimate legacy entitlement.

**Recommended Phase 5B safety choice:** in the supported migration-enabled runtime, a required missing snapshot stops completion through existing safe error handling; data-access failures propagate and roll back. Do not pay global fallback on an unknown outcome. Use the existing conflict/error response conventions without a new endpoint/DTO. Any schema-probe adjustment should be limited to this accounting path, rather than globally changing discovery/availability or unrelated compatibility behavior.

This is a proposed change to failure/compatibility handling and needs approval alongside F1. V25 already backfilled pre-existing orders with **LEGACY_V1**, and checkout creates new **E2F_U1_V1** rows. A test that inserts orders after migrations without their snapshot is not proof that production requires unpriced fallback. [V25 backfill][snapshot-schema], [capture][capture], [schema probe][schema-probe], [raw Rider fixture][raw-fixture].

If Business/Finance requires completion of genuinely snapshot-less legacy orders, define their identification and authoritative amount **separately before implementation**. Do not invent a creation-date cut-off, new feature flag, pay rate or schema workaround in F1. Do not remove a proven legitimate compatibility case merely to make tests green.

### 5.3 Backend-only scope

| Proposed file/component | Minimal impact |
|---|---|
| `DeliveryAssignmentService.java` | Shared helper, replace divergent completion calls, narrow modern finality lock-order alignment; preserve terminal no-op/replay and existing guards |
| `DeliveryEconomicsService.java` | Reuse calculation/posting unchanged; only a narrowly approved missing-snapshot/query-failure distinction if required by section 5.2 |
| Existing Rider/economics PostgreSQL tests + proposed focused completion-accounting tests | Add real endpoint, snapshot, replay, concurrency and rollback assertions; correct incomplete test fixtures without weakening their original assertions |
| Repositories | Reuse existing locks. A narrowly scoped repository/refresh addition only if PostgreSQL evidence requires it |
| Admin, Rider and Customer apps | **No change required for F1**; requests/DTOs and gross-earning meaning preserved. F3 UI/source work remains separate |
| Migrations, live QA data, prices/fees, payment/order rules, discovery | **No change proposed for F1** |

A future partial unique BASE index could add defence against arbitrary concurrent internal calls, but it needs a duplicate inventory and separate migration approval. It is not a substitute for completion transactions and is not assumed necessary for the API-scoped F1 correction.

## 6. Exact monetary examples and ledger expectations

**Synthetic automated-test vectors only — no approved commercial rates and no QA records to create now.** All amounts below are INR with two-decimal HALF_UP monetary rounding. Common fixture: M=500.00, P=0, commission rate 10% → C=50.00, seller tax credit=0, customer tax/platform fee=0, hold H=0 unless overridden. The 10%/pay amounts test arithmetic; they are not proposed pilot prices or seed approvals.

Let S be seller delivery entitlement, Fₛ seller delivery service fee, Gᵣ/Fᵣ/Nᵣ Rider gross/fee/net and Gₚ/Fₚ/Nₚ provider gross/fee/net. Current delivery invariants are:

```text
Seller net = M + P + S − Fₛ − C                 (seller tax credit is zero here)
Nᵣ = Gᵣ − Fᵣ;   Nₚ = Gₚ − Fₚ
Subsidy = max(S + Gᵣ + Gₚ − D, 0)
Margin = max(D + Subsidy − S − Gᵣ − Gₚ, 0)
D + Subsidy = (S − Fₛ) + Nᵣ + Nₚ + Margin + Fₛ + Fᵣ + Fₚ
```

The last equation is a **delivery allocation** invariant. It is not full bank reconciliation or platform profit after taxes, payment-provider charges and refunds.

| Vector / supported policy | D | Seller net | Rider G / fee / net | Provider G / fee / net | Margin / subsidy | Required delivered accounting |
|---|---:|---:|---|---|---|---|
| A — PLATFORM → RIDER, no fee | 40.00 | 450.00 | 50 / 0 / 50 | 0 / 0 / 0 | 0 / 10 | BASE 50; RIDER PAYABLE (50,0,50); no platform margin/service row |
| B — PLATFORM → RIDER, surplus | 70.00 | 450.00 | 50 / 0 / 50 | 0 / 0 / 0 | 20 / 0 | BASE 50; RIDER PAYABLE (50,0,50); PLATFORM_DELIVERY_REVENUE 20 |
| C — PLATFORM → RIDER, fixed Rider fee | 40.00 | 450.00 | 50 / 5 / 45 | 0 / 0 / 0 | 0 / 10 | BASE **50**, not 45 or 95; RIDER PAYABLE (50,5,45); PLATFORM_SERVICE_FEE 5 |
| D — PLATFORM, free customer delivery | 0.00 | 450.00 | 50 / 0 / 50 | 0 / 0 / 0 | 0 / 50 | BASE 50; RIDER PAYABLE 50; subsidy **snapshot** 50, no invented subsidy settlement component |
| E — SELLER → SELLER, no fee | 40.00 | 490.00 | 0 / 0 / 0 | 0 / 0 / 0 | 0 / 0 | Seller ledger includes delivery credit 40; **no BASE, no delivery PAYABLE** |
| F — SELLER → SELLER, fixed seller fee | 40.00 | 485.00 | 0 / 0 / 0 | 0 / 0 / 0 | 0 / 0 | Seller ledger includes delivery credit 40 and service-fee debit 5; no BASE/PAYABLE; PLATFORM_SERVICE_FEE 5 |
| G — THIRD_PARTY → DELIVERY_PROVIDER, fixed provider fee | 0.00 | 450.00 | 0 / 0 / 0 | 65 / 5 / 60 | 0 / 65 | **No Rider BASE**; matching PROVIDER PAYABLE (65,5,60); PLATFORM_SERVICE_FEE 5 |
| H — THIRD_PARTY → RIDER, no fee | 60.00 | 450.00 | 55 / 0 / 55 | 0 / 0 / 0 | 5 / 0 | BASE 55 to assigned eligible Rider; RIDER PAYABLE (55,0,55); PLATFORM_DELIVERY_REVENUE 5 |
| I — PLATFORM → RIDER, genuine zero pay | 0.00 | 450.00 | 0 / 0 / 0 | 0 / 0 / 0 | 0 / 0 | **No BASE**; one zero-net RIDER PAYABLE as current hook specifies; no fallback 50 |

These preserve already supported owner/recipient combinations; E–H are regression coverage, not authorisation to include those delivery models in the pilot. Add percentage-fee and capped-fee boundary vectors without changing the existing fee formula.

For a successful completion in these vectors:

- Assignment → **DELIVERED**, active false, terminal active key null; Order → **DELIVERED**; shipment delivered timestamp set.
- Financial snapshot, its currency/provider/recipient and all pay amounts remain unchanged.
- Every delivery settlement row is initially **PENDING**, not PAID or seller AVAILABLE.
- Seller ledger is already generated at checkout. With Payment SUCCESS/H=0, its existing entries become AVAILABLE with signed total shown above; with H=2 they remain PENDING and `availableAt = deliveredAt + 2 days`. F1 adds no second seller credit.
- Each expected component has exactly one key for the returned assignment ID. Gross BASE appears at most once and is never added to net payable as another liability.

Source formulas and exact components: [capture][capture], [economics hook][economics], [seller calculator][seller-calc], [seller eligibility][seller-eligibility].

## 7. Focused test matrix — planned, NOT EXECUTED

### Required automated fixtures and boundaries

Reuse the repository's **migration-enabled PostgreSQL Testcontainers** convention (`postgres:17-alpine`, Flyway enabled, Hibernate validate, seeds/notification dispatch disabled). Generate test data inside the container through existing checkout/capture/services where relevant; assert a real **E2F_U1_V1** snapshot exists before endpoint tests. Use mocked/local provider boundaries; **no Razorpay calls or live QA database**.

Existing `DeliveryEconomicsPostgresqlIntegrationTest` demonstrates direct hook arithmetic/sequential replay; it does not prove the modern completion API invokes the hook. Existing `riderCodLifecycleAuthorizesLocationAndKeepsCashSeparateFromEarnings` checks BASE 50 and COD custody, but its raw fixture inserts an order without calling financial capture. Preserve that test's ownership/location/PIN/COD assertions while making financial fixtures explicit. [Economics tests][econ-tests], [modern flow test][modern-test], [raw fixture][raw-fixture].

| Test ID / scenario | Exact expected result / invariant |
|---|---|
| T01 — Modern Online API completion, vector A | Traverse confirmation → real deliver endpoint; one BASE 50 and one Rider PAYABLE (50,0,50), correct IDs/currency, delivered states, seller AVAILABLE 450. This must reproduce missing delivery accounting before the fix |
| T02 — Legacy API completion, A | OUT_FOR_DELIVERY → deliver, valid location/proof; same monetary rows and seller eligibility as T01. Cover ARRIVED_CUSTOMER legacy compatibility separately |
| T03 — PLATFORM surplus, B, both paths | BASE/payable 50; one margin 20 row; snapshot subsidy 0; exact conservation equation |
| T04 — Rider fee, C, both paths | One gross BASE 50, one net payable 45 with fee 5, one platform service row 5; never BASE 45 plus BASE 50; no F3 UI reinterpretation |
| T05 — Free delivery, D, both paths | Customer D=0, Rider net 50, subsidy snapshot 50; no silently reduced Rider pay or new subsidy component |
| T06 — SELLER E and seller-fee F | No Rider BASE and no duplicate seller delivery PAYABLE; existing seller signed totals 490/485; F adds only the intended platform service row 5 |
| T07 — THIRD_PARTY provider G | Exact provider ID, gross65/fee5/net60; zero Rider BASE; service5/subsidy65; current provider affiliation enforced |
| T08 — THIRD_PARTY direct Rider H | Exact assigned eligible Rider, BASE55/net55; no second agency payable; margin5; selected provider unchanged |
| T09 — Zero pay I | Hook handled=true; no BASE/fallback; one existing-model zero payable; all other components absent |
| T10 — Snapshot immutability | After capture, change current provider base/store default policy in the isolated fixture; complete A/C/G using the original snapshot amounts, provider/recipient/currency. Never recapture/reprice at completion |
| T11 — Repeat public deliver, same/different key | Completed assignment returns existing state according to supported replay contract; no extra BASE, financial component, delivered history/outbox, seller transition or action-key write |
| T12 — Simultaneous modern completion, same key | Independent transactions/connections and synchronized start; exactly one committed completion and posting set. Re-read final DB state; acceptable losing result is established idempotent success or safe contract 4xx, never duplicate funds/500 |
| T13 — Concurrent different keys / completion paths | At most one valid finality winner. Assert counts/amounts, bounded lock wait and no deadlock; test endpoint re-dispatch if state changes while a request waits |
| T14 — Stale version, wrong Rider, wrong provider at assignment, inactive/reassigned assignment | Existing 4xx; zero new earnings/payables/seller release for rejected request; only the valid current Rider can earn. Exercise the existing provider restriction during assignment, not an invented completion-time provider policy. An old cancelled assignment does not receive completion pay |
| T15 — Pending/cancelled order guards | Online PENDING with normal Order CREATED cannot reach shipment/completion; COD PENDING with SHIPPED order must reject confirm/deliver; CANCELLED order cannot deliver. Business-ledger deltas zero |
| T16 — Inconsistent Online state characterization | A deliberately inconsistent SHIPPED + Razorpay PENDING fixture is **not currently guarded by a universal payment-SUCCESS check**. Characterize it, do not silently add a new F1 payment rule. Seller entries must remain PENDING; flag any completion/payable outcome for F6/policy review before pilot |
| T17 — Seller hold/eligibility | SUCCESS/H0 gives AVAILABLE total from vector; SUCCESS/H2 leaves PENDING with exact availability time; absent/non-success payment never releases seller ledger. Replay does not move the original hold anchor |
| T18 — PIN/arrival failures | Existing 422/429/location/state errors; no shipment/financial completion. PIN attempt/audit writes may persist independently as designed; do not assert every table is unchanged |
| T19 — Accounting failure after shipment/seller work | Inject failure in the accounting path; outer transaction restores original shipment/order/assignment state, seller eligibility, histories/action key/outbox and financial rows. REQUIRES_NEW PIN audit may remain. No fallback pay on failure |
| T20 — Missing current snapshot / datasource error | Under the recommended approved strict boundary: required row absent → safe failure/no completion; SQL failure propagates rollback. Do not produce successful completion with guessed global BASE |
| T21 — Explicit LEGACY_V1 compatibility | Isolated legacy snapshot with Rider amounts zero and provider base **37.00**: characterize existing hook's BASE/net37 behavior, not global50; no recalculation for E2F_U1_V1. This expectation is conditional on section 10 legacy approval |
| T22 — Pre-existing matching/mismatched postings | A sequential hook replay with matching rows leaves counts/amounts unchanged. Already DELIVERED cases with missing/wrong rows remain unchanged by API retry. Unexpected mismatched financial rows on a still-active assignment are a reconciliation blocker, not permission to overwrite/issue a second earning |
| T23 — Lock ordering / mixed Admin operation | Overlap completion with supported order-first override/reassignment; one valid winner or bounded conflict, no duplicate financial rows/deadlock. Keep PIN verification outside outer held finality locks |
| T24 — Unrelated historical preservation | Snapshot fingerprints of unrelated and already-terminal orders/ledgers unchanged; no job, migration, startup hook or repeated delivery endpoint repairs history |
| T25 — Unit dispatch / exclusive branches | Focused mocked-service tests prove one economics invocation on each successful path; handled=true including SELLER/zero never invokes fallback; invalid/replayed completion does not invoke posting; failure is not swallowed |
| T26 — Existing commerce compatibility | Run existing SellerSettlement, RiderDelivery, DeliveryEconomics, payment/checkout/address suites and migration checks; no Store/Product/Cart/Checkout DTO, payment, discovery or UI change |

**Payment guard precision:** normal prepaid flow confirms the order only after verified payment; the completion guard itself explicitly checks COD success, not all online payment statuses. F1 must preserve current business rules. Strengthening that invariant is an explicit F6/scope decision, not a hidden condition added to make T16 pass. [Shipment guards][shipment], [payment verification][payment].

Concurrency tests must use separate committed fixtures/EntityManagers and latches/barriers with bounded timeouts. Do not hide serialization inside one test transaction or prove concurrency with only sequential calls. Assert committed rows/versions/history after all workers end; separately count delivery components, seller entries and BASE. Direct parallel hook invocation without its finality lock is outside the promised API guarantee and cannot be cited as already safe.

Proposed test placement: extend existing PostgreSQL classes where fixtures fit; a focused new `RiderCompletionAccountingPostgresqlIntegrationTest` and small JVM dispatch test are reasonable if they avoid weakening/duplicating fixtures. These files **do not exist as changes from Phase 5A**.

Future commands, only after Phase 5B approval; not run here:

```text
./mvnw -Dtest=RiderCompletionAccountingPostgresqlIntegrationTest,RiderDeliveryPostgresqlIntegrationTest,DeliveryEconomicsPostgresqlIntegrationTest,SellerSettlementPostgresqlIntegrationTest test
./mvnw verify
```

The final selection must include the actual new JVM test class and any additional changed regression class. Report real pass/fail/skip counts; no H2-only or Hibernate-generated-schema substitution for the PostgreSQL accounting/locking cases.

## 8. Historical repair — separate scope, no automatic backfill

F1 affects newly successful, eligible completion transactions. An already DELIVERED assignment must keep no-write replay behavior even if its old accounting is incomplete.

A later repair proposal would first perform separately approved read-only selection of: terminal DELIVERED assignments/orders, snapshot calculation version and amounts, BASE rows, expected delivery keys, seller ledger, payout reservations/PAID evidence, refund rows, assigned Rider/provider and currency. Separate missing rows from duplicates, wrong amounts, zero entitlements and explicit legacy values. Establish per-order responsibility and Finance-approved deltas, with immutable before/after evidence and a restore-tested backup.

Do not infer historical pay from current global/provider rates, delete an existing earning, replay shipment/seller eligibility or insert payables that may already have been externally paid. Remediation must specify append-only adjustments/idempotency and external reconciliation. Any migration, correction command or production/QA write requires its own approval. No affected-row count is claimed: no database inventory was performed here.

## 9. Dependencies on F2–F6 and recommended sequence

| Correction | Independent work / dependencies | Admin / Rider / Customer impact |
|---|---|---|
| **F1 — Completion accounting** | Existing current-snapshot posting can be corrected without choosing new rates or waiting for refund/revenue redesign. Requires technical approvals below and PostgreSQL proof. Does not close F2–F6 | **Backend/tests only**; no app/API/schema change proposed |
| **F2 — Refund ownership** | Design component ownership from D14–D16 first. Calculations can be developed separately; final integration depends on F5's safe treatment of PROCESSING/unknown transfers and F1/F3 liability representation | Backend required; existing Admin refund fields may remain if contract unchanged. New responsibility inputs/statement fields would need separately reviewed Admin changes |
| **F3 — Authoritative Rider payout** | Can design canonical source alongside F1; acceptance depends on correct F1 postings and D08/D09/D13/D17. Must not count BASE and net payable twice or erase gross history | Backend and **Rider presentation/model integration expected**; Admin evidence/reference/status UI may need changes. No automatic bank-transfer system implied |
| **F4 — Recognized revenue/reconciliation** | Query work can start independently, but acceptance depends on approved recognition/fees/currency rules, F1 delivery entries, F2 refunds, F3 payouts and F6 capture finality | Backend plus **Admin revenue/reconciliation labels/filters** as required; Rider/Customer not intrinsically required |
| **F5 — Uncertain external seller payout** | Resolve D18 before changing automatic batch release. Can proceed independently of F1; must precede acceptance of F2 refunds during payout | Backend guards/state and **Admin operator workflow** likely required; any new persisted state/migration must be separately approved |
| **F6 — Late/missed capture** | Resolve D02 and late-capture/cancellation policy; existing provider verification/locks reusable. Independent of F1; feeds F4 and must be accepted before prepaid pilot | Backend/provider Test Mode QA required; Customer recovery/status UI only if contract/behavior needs it. No F1 payment-rule change |

Recommended order:

1. Review/sign the decision register; separately authorize the precise F1 technical scope. Full commercial/legal sign-off is necessary before real-money pilot use, not before arithmetic-only isolated F1 tests.
2. **Phase 5B: F1 current-snapshot wiring, finality/replay safety and regression tests**, with the approved legacy/missing-data boundary. No historical repairs or QA backend restart.
3. Resolve **F5 uncertain-transfer** and **F6 capture-finality** policies/designs. These can proceed independently; no new payout or payment transactions are implied.
4. Correct **F2 refund components** against approved responsibility and F5 safeguards; integrate before/during/after payout cases.
5. Complete **F3 canonical Rider statements/status**, retaining gross/net distinction and approved manual payout evidence.
6. Complete **F4 revenue/reconciliation** against the accepted financial lifecycle, then run the separately authorised full Test Mode → merchant → Rider → refund → payout/reconciliation rehearsal.

Current dependency evidence: [F2 calculation][partial], [seller refund/release][seller-refunds], [F3 summary][rider-summary], [delivery status update][delivery-transition], [F4 query][revenue], [F5 payout][payout], [F6 verification/status/webhooks][payment], [status read][status], [webhook][webhook]. Fixing F1 alone never constitutes a real-money launch GO.

## 10. Required human approvals and Phase 5B gate

| Approval | Recommended decision / unresolved boundary |
|---|---|
| H1 — Exact engineering scope | Authorize backend-only F1 shared posting helper, modern completion order-before-assignment locking and focused JVM/PostgreSQL tests; preserve routes, DTOs, monetary formulas and selected provider/recipient |
| H2 — Missing current snapshot / failure behavior | Approve strict rollback/error rather than invented fallback pay for a migration-enabled current order; SQL failure must not be interpreted as compatibility. This is an explicit failure-handling change, not yet authorised |
| H3 — Legacy in-flight policy | Acknowledge existing LEGACY_V1 live-provider-base exception, or exclude those orders pending separate approved reconciliation. No guessed historical rate, new compatibility flag or automatic backfill |
| H4 — Exactly-once boundary | Accept API-scoped serialization + existing delivery keys as the initial design; require independent PostgreSQL proof. Any demonstrated need for a new BASE uniqueness migration or broader lock refactor returns for separate scope approval |
| H5 — Test environment | Authorize disposable automated PostgreSQL fixtures only; no `foodnest_e2e_e2f` mutation, provider call, live payment or backend restart. Test values in section 6 remain synthetic |
| H6 — Financial/compliance decisions | Business/Finance owns D01–D21; actual account owner/beneficiary and legal/tax confirmations remain **unverified/unresolved**. They are not filled by source defaults or this technical plan |

**CONDITIONAL GO for a focused Phase 5B implementation after H1–H5 are explicitly approved and the legacy/failure boundary is unambiguous. NO-GO to execute implementation under the current read-only task.** If approval is narrower than this design, limit the patch accordingly and report any acceptance criterion that remains blocked; do not silently expand F1 into financial-policy, schema or historical-data work.

Phase 5A validation consists of targeted source/migration/test comparisons and file-preservation checks only. No runtime concurrency/payment test result is claimed. All existing repository work is retained. The QA environment, discovery-disabled configuration, financial records and services were untouched; no commit or push was created. **Stop after this report.**

[controller]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/controller/RiderDeliveryController.java:76
[dispatch]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:326
[modern]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:340
[legacy]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:453
[base]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:600
[replay]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:440
[assignment-locks]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/repository/DeliveryAssignmentRepository.java:20
[assignment-entity]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/entity/DeliveryAssignment.java:74
[pin]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryPinService.java:69
[shipment]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/ShipmentService.java:139
[seller-eligibility]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerSettlementLifecycleService.java:90
[seller-life]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerSettlementLifecycleService.java:47
[seller-calc]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerSettlementCalculationService.java:16
[capture]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:43
[economics]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:126
[writer]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:415
[schema-probe]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:374
[snapshot-schema]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/resources/db/migration/V25__flexible_delivery_economics.sql:65
[settlement-schema]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/resources/db/migration/V25__flexible_delivery_economics.sql:101
[earning-schema]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/resources/db/migration/V17__bazaarilla_rider_operations.sql:142
[action-schema]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/resources/db/migration/V17__bazaarilla_rider_operations.sql:106
[override]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:171
[rider-ui]: /home/amit/AndroidStudioProjects/thinking/Rider/BazaarillaRider-e2f-u1/app/src/main/java/com/orangejumbo/bazaarilla/rider/ui/Screens.kt:449
[rider-api]: /home/amit/AndroidStudioProjects/thinking/Rider/BazaarillaRider-e2f-u1/app/src/main/java/com/orangejumbo/bazaarilla/rider/data/RiderApi.kt:39
[rider-summary]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/RiderOperationsService.java:118
[econ-tests]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/test/java/com/amit/orderbackend/service/DeliveryEconomicsPostgresqlIntegrationTest.java:43
[modern-test]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/test/java/com/amit/orderbackend/service/RiderDeliveryPostgresqlIntegrationTest.java:360
[raw-fixture]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/test/java/com/amit/orderbackend/service/RiderDeliveryPostgresqlIntegrationTest.java:632
[checkout]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/CheckoutService.java:157
[provider]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/payment/RazorpayPaymentProvider.java:23
[payment]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PaymentService.java:99
[cod]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PaymentService.java:158
[cash]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:422
[payout]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PayoutService.java:38
[partial]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PartialRefundService.java:49
[seller-refunds]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerSettlementLifecycleService.java:118
[delivery-refund]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:180
[delivery-transition]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:319
[revenue]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:332
[financial]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/FinancialCalculationService.java:37
[settlement-config]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SettlementConfigurationService.java:16
[tax-ui]: /home/amit/IdeaProjects/Admin/Oct/Oct-7/src/pages/FinancialSettingsPage.tsx:60
[status]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PaymentService.java:272
[webhook]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PaymentWebhookService.java:85
