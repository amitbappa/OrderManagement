# Bazaarilla — Pilot launch readiness gap assessment

20 October 2026. **NO-GO for a real-customer, money-collecting pilot today.** The scoped authenticated two-restaurant discovery exercise passed. Existing checkout, payment, seller ledger, manual payouts, Rider operations and Admin screens provide substantial reusable foundations. Financial lifecycle inconsistencies, incomplete external payment/fulfilment QA and unresolved operating policies remain launch gates.

**Seller Settlements/Payouts implementation and validation is required before the first real-customer order.** A small real-money pilot does not postpone that gate. The finding is not that seller settlements are absent: they already exist, with controlled integration tests. The remaining work is to make the combined collection, delivery, refund and payout lifecycle trustworthy.

## 1. Evidence boundary and preserved state

This assessment inspected current source and existing reports/artifacts. It did **not** execute tests, launch applications, authenticate users, query or change business data, restart services, activate discovery or call order/payment/settlement operations. The sole live check was an anonymous read-only discovery-capability GET: **404 DISCOVERY_NOT_ENABLED**, at **13:55 UTC**. No production environment, bank statement, Razorpay dashboard or legal determination was inspected.

The existing [Phase 4.7C-R1 report](bazaarilla-phase4-7c-r1-authenticated-android-qa.md) is the authoritative scoped device evidence. Its 20 evidence assertions cover discovery/navigation/address recovery, not commerce. Earlier [Razorpay readiness](razorpay-test-mode-phase4-2-readiness.md), [Phase 4.1 corrections](global-food-discovery-phase4-targeted-fixes.md) and [Phase 4 QA](global-food-discovery-phase4-qa-report.md) are reused with their stated limits. Older missing-local-environment blockers have been resolved; external Razorpay Test Mode completion has **not** thereby been demonstrated.

| Source reviewed | Branch / HEAD | Boundary |
|---|---|---|
| Customer Android — requested project | `feature/e2f-u1-delivery-economics` / `7e86c936e05e0454c34c20bbf728653e2374e7cb` | Incoming uncommitted work retained |
| Backend — `/home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE` | `feature/global-food-discovery-phase1` / `921fc1c2e8f81c4e7db94f776489af2341bc3e75` | Incoming uncommitted work retained; working tree is authoritative |
| Admin — `/home/amit/IdeaProjects/Admin/Oct/Oct-7` | `master` / `826c126c1414936b01e658477118d49e7b66511d` | Clean checkout; reviewed source, no browser/deployed-artifact QA |
| Rider — `/home/amit/AndroidStudioProjects/thinking/Rider/BazaarillaRider-e2f-u1` | `feature/e2f-u1-delivery-economics` / `d1cc4dc6781a3c55db0006bd129f0ffe82a90ce8` | Clean checkout; reviewed source, no Rider-device journey |

Admin/Rider deployment identity is unconfirmed. Release preparation must select the intended exact artifacts rather than assuming every local checkout is deployed. File references below point to these current checkouts. No full discovery investigation was repeated.

## 2. Capability classification

“Implemented and tested” below means the **specified scope** has recorded automated/device evidence; it never means bank/provider or production validation unless explicitly stated. Existing test artifacts were read, not freshly executed.

| Capability | Classification | Evidence and remaining boundary |
|---|---|---|
| Customer discovery, two-restaurant attribution, detail navigation, Back/mode state and address Retry | **Implemented and tested — scoped** | Actual Customer emulator execution in [R1](bazaarilla-phase4-7c-r1-authenticated-android-qa.md); retain it |
| Cart ownership, checkout repricing, variant stock locking and selected-address snapshots | **Implemented but not tested end-to-end in the current QA commerce journey** | [Checkout validation/transaction][checkout], [owned address][address], [Phase 4.1 tests](global-food-discovery-phase4-targeted-fixes.md); earlier synthetic/service evidence is not a completed current Android/Razorpay journey |
| Android Pay Online and native Razorpay order/signature/capture verification | **Implemented but not tested end-to-end with the external Test Mode provider** | [Android payment state][android-payment], [SDK host][sdk], [provider adapter][provider], [verification][payment]; no new Sandbox method needed |
| Webhook confirmation, sequential duplicate handling and refund events | **Implemented but not tested end-to-end externally** | [signed webhook ingress][webhook-controller], [capture/refund dispatcher][webhook]; actual delivery, concurrency and missed-callback recovery remain gates |
| Outstanding capture reconciliation / late capture after cancellation | **Partially implemented** | GET payment status reconciles refunds, not outstanding captures; non-CREATED order capture paths do not resolve collected funds automatically ([payment][payment], [status read][status], [webhook][webhook]) |
| Full and component partial refunds | **Partially implemented** | Existing provider/manual paths, history, caps and idempotency; delivery ownership is inconsistent across ledgers, described below ([refund][refund], [partial refunds][partial], [seller reversals][seller-refunds]) |
| COD collection policy | **Partially implemented** | Platform-only final-checkout restriction and Admin-authoritative collection exist; preview eligibility and cash-remittance closure remain gaps ([economics capture][capture], [COD][cod], [cash ledger][cash]) |
| Seller merchandise/promotion/commission calculations and balance ledger | **Implemented and tested — controlled fixtures** | [calculation][seller-calc], [lifecycle][seller-life], [signed balances][seller-query], [PostgreSQL tests][seller-tests]; delivery-related refund caveat remains |
| Seller manual payout batches, reservation, failure release and history | **Implemented and tested — controlled fixtures** | [payout service][payout], [Admin][admin-seller], [seller read-only view][seller-ui]; real transfer and settlement reconciliation untested |
| Automatic bank/provider disbursement to sellers | **Missing in the reviewed payout path** | Payout provider is MANUAL; recording PAID does not execute a transfer ([payout][payout]). Automation can wait if a verified, approved manual process is used |
| Rider dispatch, provider isolation, arrival checks, PIN handoff and COD state guards | **Implemented and tested — controlled backend fixtures; live app journey untested** | [Rider API][rider-api], [arrival guard][arrival], [delivery actions][operational], [integration tests][rider-tests] |
| Rider earnings, delivery-provider payables and payout visibility | **Partially implemented** | Two completion paths and two payout representations diverge; gross earnings, net payables and PAID history are not consistently connected ([completion][completion], [delivery ledgers][delivery-ledger], [Rider summary][rider-money]) |
| Seller/third-party/hybrid delivery accounting | **Partially implemented** | Explicit policy/snapshots/recipient ledgers exist and have [calculation tests][economics-tests]; collector metadata is not payment routing, and refund/payout closure is incomplete |
| Tax/platform-fee calculation and receipt snapshots | **Implemented and tested — generic application model** | [financial calculation][financial], [immutable receipt][receipt]; [Admin explicitly says this is not a statutory GST invoice][financial-ui] |
| Applicable taxes, invoicing issuer, marketplace/payment-custody obligations and payout deductions | **Requires business-policy or legal/compliance decision** | No jurisdictional sign-off inferred from a tax percentage field or receipt. Qualified review must decide requirements; this report makes no legal applicability/rate determination |
| Seller onboarding and operational/catalog controls | **Implemented but not tested end-to-end for a real pilot merchant** | [approval creates paused store and manager membership][onboarding], [onboarding tests][onboard-tests], existing catalog/hours Admin controls; not proof of payee/business verification |
| Admin reconciliation and audit | **Partially implemented** | Seller ledger/payout history, delivery-economics audit, support/refund history and financial snapshots exist. Aggregate revenue and cash/bank reconciliation are incomplete ([Admin routes][admin-settlements], [delivery Admin][admin-economics], [revenue][revenue]) |
| Release, backup, monitoring and incident readiness | **Partially implemented / deployment evidence pending** | Existing [release checklist][release], [health/runtime][runtime], [observability foundation][observability], [Customer release configuration][android-release]. No current pilot release/deployment certification |

## 3. Actual financial flow and consistency

### Collection and seller entitlement

**Online:** the backend uses one configured Razorpay credential pair to create the provider order; the Android SDK receives that backend's public key and provider order ID. The inspected request has no connected-account split/transfer instruction. The provider account behind that configuration is therefore the technical collection endpoint; its legal owner and bank settlement destination were not verified. `paymentCollectorSnapshot` is metadata and does not reroute that request. [Provider][provider], [payment initialization][payment], [delivery snapshots][capture].

**COD:** an order is confirmed with Payment PENDING. Only an Admin can record collection after shipment; the Rider must see Payment SUCCESS before completing COD delivery. A separate Rider cash-custody record is written. These facts do not establish that cash reached a platform bank account. [COD service][cod], [Rider cash ledger][cash], [delivery guard][operational].

**Seller ledger:** let M be discounted merchandise, P the platform-funded promotion contribution and C commission. The initial calculator credits M + P + delivery − C, with seller tax credit zero; checkout then applies delivery ownership **before** creating the seller's pending ledger entries:

- Platform/third-party delivery removes the generic seller delivery credit.
- Seller delivery credits the customer delivery fee to the seller, less any configured seller delivery service fee.
- Commission is calculated on **M + P**, using the rate snapshotted at checkout.
- Seller entries become available only after **DELIVERED + Payment SUCCESS + the snapshotted hold period**. Cancellation reverses pending/available entries; refunds add/release liabilities as applicable.

These are existing code rules, not newly approved commercial terms. [Seller calculation][seller-calc], [checkout call order][checkout], [delivery adjustment][capture], [eligibility/lifecycle][seller-life].

**Seller payout:** Admin creates a batch claiming all available signed entries for that store/currency. Locks, idempotency keys and active-entry uniqueness prevent ordinary duplicate reservation. READY → PROCESSING → PAID is manual; PAID requires an external reference and records ledger/history transitions. Actual recipient verification, transfer execution and bank matching must happen outside this code. [Payouts][payout], [constraints][seller-schema], [Admin screen][admin-seller].

### Delivery-fee custody and distribution

| Model | Existing allocation | Pilot implication |
|---|---|---|
| PLATFORM / recipient RIDER | Seller delivery credit zero; Rider gross uses provider base pay, net subtracts Rider fee; customer delivery fee surplus becomes platform margin, shortfall an explicit subsidy | Fee charged to customer is not automatically equal to Rider pay. Approve both and reconcile the subsidy |
| SELLER | Seller receives customer delivery fee, possibly less seller service fee; ordinary seller-recipient configuration has no Rider earning | Do not pay both the seller and a platform Rider for the same component without an approved policy |
| THIRD_PARTY | Provider or Rider entitlement follows configured recipient/base pay; fee/net/subsidy are snapshotted | Provider affiliation, compensation responsibility and settlement process must agree; defer this model for the minimum pilot |
| Collector/beneficiary metadata | Stored on the order; allocation uses owner/recipient/payer calculations | Labels alone do not prove routing or custody. Freeze reviewed compatible combinations; do not expose every enum combination as an approved financial model |

Source: [capture calculation][capture], [delivered ledger generation][delivery-ledger], [provider/policy validation][policy], [V25 defaults/schema][delivery-schema]. There is no implemented automatic transfer implied by delivery settlement status changes.

### Verified source-level inconsistencies

These are **confirmed current control-flow/query findings**, not newly reproduced live financial transactions. Fixes require separate approval and regression reproduction.

**F1 — Modern Rider completion omits the financial hook.** The Rider UI moves through DELIVERY_CONFIRMATION and invokes `deliver`; the backend dispatches that state to `operationalAction`. Its delivered branch calls `recordBaseEarning` with the global fallback amount, but not `DeliveryEconomicsService.onDelivered`. The older transition branch calls the economics hook. Therefore the modern path can complete an order and create a fallback earning without its snapshotted delivery payable/platform revenue/service-fee entries. Seller eligibility still runs through ShipmentService; that does not repair the missing delivery entries. [Rider actions][rider-actions], [dispatch][dispatch], [modern branch][operational], [legacy branch][completion], [fallback earning][fallback], [shipment][shipment]. **P0.**

**F2 — Partial delivery refunds charge the seller regardless of delivery ownership.** `PartialRefundService` includes the entire delivery refund in `sellerGross`/`sellerNetDebit`. Seller lifecycle then appends `PARTIAL_REFUND_DELIVERY_DEBIT` unconditionally, while a second delivery ledger records the configured compensation party. There is no owner check linking those two effects. Example from code arithmetic: M=₹500, delivery=₹40, zero commission, PLATFORM delivery and PLATFORM compensation responsibility → seller originally earns ₹500; a delivery-only ₹40 partial refund nevertheless reduces its seller ledger to ₹460, alongside a platform responsibility entry. That conflicts with the snapshotted ownership/responsibility. Existing refund tests use legacy seller-owned economics and do not establish coverage for this combination. [Refund calculation][partial], [seller partial entries][seller-refunds], [responsibility entries][delivery-refund], [tests][partial-tests]. **P0.**

**F3 — Rider payout status and net/gross representations diverge.** Admin marks `delivery_settlement_entries` PAID, but the Rider earnings endpoint reads latest payout from **rider_payouts**, and cash-settled history from **rider_cash_settlements**. The reviewed runtime source contains reads/schema for those legacy tables but no write operation closing them from the new Admin transition. Rider earnings sum gross `rider_earnings` without the delivery fee deductions; the UI does not show the newer net payable alongside it. A PAID Admin entry is therefore not evidence of a visible Rider payout record or reconciled cash remittance. [Admin transition][delivery-transition], [summary/history queries][rider-money], [Rider Earnings screen][rider-screen], [Admin page][admin-delivery]. **P0 for a Rider-operated pilot.**

**F4 — Revenue totals are checkout snapshots, not recognized/reconciled platform revenue.** The query sums **all** financial snapshots without payment/order status, refund adjustment or period filters, and uses `max(currency)` for the combined currency label. Snapshots are created at checkout, before payment/delivery. Unpaid/cancelled/refunded orders can remain in the headline total; mixed currencies would be added numerically. The Admin screen labels the result Net platform revenue. Delivery refund responsibility rows also carry negative `adjustment_amount` but zero `net_amount`; the summary sums net separately, so it cannot be treated as an automatically netted payable. [Revenue query][revenue], [snapshot timing][checkout], [refund entries][delivery-refund], [summaries][delivery-summary], [Admin label][admin-revenue]. **P0 for using these figures for reconciliation/payout sign-off**; a separately verified complete per-order reconciliation can be the limited-pilot alternative while the dashboard is explicitly excluded as accounting authority.

**F5 — External-transfer ambiguity is not closed by local ledger idempotency.** Refunding an included seller order automatically fails/releases an IN_PAYOUT batch, including PROCESSING batches. If an external transfer has already been sent but not recorded PAID, releasing its entries can make them payable again while the transfer is still real. Existing tests verify local release, not a bank-transfer race. Require a defined “sent/unknown/confirmed” operating rule and transaction evidence before release/retry. [Refund payout release][seller-refunds], [manual processing/paid/release][payout], [processing-refund test][seller-tests]. **P0 operational gate**; assess whether code needs an additional guard/state after that policy is approved.

**F6 — Lost/late payment confirmation remains a recovery gap.** Status refresh does not fetch an outstanding provider capture. Verification on a cancelled/non-CREATED order preserves correlation without confirming payment; captured-event processing ignores non-CREATED orders. Cancellation only requests a refund for a payment already recorded SUCCESS. A capture arriving after local cancellation therefore needs an explicit reconciliation/refund policy, rather than being assumed harmless. Concurrent SDK/webhook side effects also lack demonstrated serialization despite available repository locks. [Status read][status], [verification][payment], [webhook][webhook], [cancellation][cancel], [lock methods][payment-locks]. **P0 before Online pilot acceptance.**

## 4. Prioritized gap table

P0 = must close, or prove an explicitly approved scope exclusion/control, before accepting real customer money/orders. P1 = needed for reliable operation as volume grows; some require a staffed manual control from day one. P2 = can wait outside the chosen pilot scope.

| Priority / ID | Gap and current classification | Smallest required action / acceptance evidence | Owner |
|---|---|---|---|
| **P0-01** | Financial operating contract — **Requires policy/compliance decision** | Approve collection-account owner, merchant/rider payees, commission base/rate, fee custody, subsidy, hold, payout cadence, negative balances, refunds and responsibility. Produce one reconciled per-order money-flow specification | Business + Finance + qualified compliance review |
| **P0-02** | Rider completion hook, F1 — **Partially implemented** | Reuse the existing economics hook for every supported completion path, once; test both API paths, replay, provider pay and fee/subsidy snapshots | Backend |
| **P0-03** | Ownership-aware refund accounting, F2/F4 — **Partially implemented** | Reconcile seller, Rider/provider and platform effects for full/partial refunds, before/during/after payout. Ensure responsibility adjustments affect the authoritative balance, not only a descriptive row | Backend + Finance |
| **P0-04** | Rider payout/cash closure, F3 — **Partially implemented** | Choose one authoritative payable/status source; connect Admin tracking and Rider display, retain gross/net/fees separately; require identifiable manual payout evidence. Close cash remittance if COD is in scope | Backend + Rider + Admin + Operations |
| **P0-05** | Razorpay real Test Mode journey/recovery — **Implemented but not tested E2E / partial recovery** | Approved Test credentials/account, signed reachable QA webhooks; success/fail/cancel/process-loss/late-capture/refund/concurrent replay tests with matching order and provider evidence. No live keys needed for this rehearsal | Payments + Android + QA |
| **P0-06** | Seller actual payout/reconciliation, F5 — **Implemented but not tested E2E** | Use existing manual batches; verify destination independently, reconcile external reference/amount, handle uncertain PROCESSING/refund outcomes and prove one actual liability per paid transfer in an authorized rehearsal | Finance + Admin + Backend |
| **P0-07** | Tax/invoice/custody responsibilities — **Requires legal/compliance decision; statutory capability unverified/missing in reviewed model** | Determine applicable documents, issuer and collection/remittance responsibilities; implement only the resulting gaps or approve a valid external process. Generic receipt/tax-zero settings are not a substitute for this decision | Finance/compliance + Business |
| **P0-08** | Real fulfilment/service area — **Implemented but not tested E2E; policy unresolved** | Real approved merchant/operator, real products/prices/stock, pickup coordinates, permitted customer coordinates, working Rider/provider and office verification. Define/enforce accepted area and staffing; exercise geofence/PIN delivery | Operations + Merchant/Admin + Rider + QA |
| **P0-09** | Deployable pilot baseline — **Partially implemented** | Select immutable compatible backend/Admin/Customer/Rider artifacts; safe migration/backup/restore, HTTPS, secrets, release signing/minification QA, monitored health and rollback drill. Current local HTTP debug QA is not that baseline | Release/Infrastructure |
| **P0-10** | Daily financial control, F4 — **Partially implemented** | Match provider capture/refund/fees/bank movements to order/payment ledger and merchant/rider liabilities/payouts. Correct or exclude misleading aggregates; investigate every unmatched item before paying | Finance + Backend/Admin |
| **P0-11** | Enforce chosen payment/delivery/channel scope — **Partially implemented / policy decision** | If choosing prepaid Food/platform delivery, prevent unsupported COD, Market and delivery-policy combinations through reviewed enforceable controls. Current preview lists COD globally, while final capture rejects seller/third-party COD | Backend + Android/Admin + Business |
| **P1-01** | Financial policy-change audit/concurrency — **Partial** | Seller settlement configuration update has a store lock but no actor/reason/history or expected-version request; platform settings retain latest updater/version. Freeze pilot policies with a signed register; add historical/versioned changes before delegated or frequent edits ([configuration][settlement-config], [platform settings][platform-config]) | Backend + Finance/Admin |
| **P1-02** | Unpaid abandoned checkout/stock — **Partial operational closure** | Checkout decrements stock before Online success; cancellation restores it. No expiry/reconciliation job was found in the inspected checkout/order/payment paths. Staff an approved pending-order review and late-capture-safe cancellation process; automation can follow ([checkout][checkout], [cancel][cancel]) | Operations + Backend |
| **P1-03** | Ledger/history completeness in Admin — **Partial UI** | Seller page consumes the first page's `.content` without navigation controls. Use complete protected API pagination for day-one reconciliation; add visible pagination/export before growing data ([Admin seller page][admin-seller], [query][seller-query]) | Admin + Operations |
| **P1-04** | Notifications/support/dispatch operations — **Implemented, live delivery unverified here** | Prove actual merchant/Rider notification receipt, support escalation and retry handling. Staffed polling may support a tiny pilot only with agreed response/dispatch times; local QA intentionally disabled dispatch/push | Operations + QA |
| **P1-05** | Wider device/network/performance cases — **Not completed for this release** | Minified current Customer/Rider device QA, token expiry/relogin during checkout, poor network, background tracking, permission loss, safe retries and bounded load/connection-pool checks | Android/Rider + QA |
| **P2-01** | Automatic seller/Rider bank payouts and richer reconciliation automation — **Missing/partial** | Can wait after verified manual transfer, evidence retention and daily reconciliation are operational; preserve existing ledger foundation | Payments + Finance |
| **P2-02** | Third-party/hybrid delivery, variable pay/incentives, multi-currency finance — **Partial** | Defer until their separate custody, net-pay and refund models are approved/tested; do not infer support from selectable metadata | Business + Backend + Finance |
| **P2-03** | Larger discovery taxonomy, dish families, nearby ranking and large-page UI coverage — **Deferred** | No need to rebuild the passed Biryani/Pizza flow. Add only verified production classifications and approved location behavior later | Catalog/Product + Backend/Android |
| **P2-04** | Market multi-store commerce — **Unsupported in current checkout** | Defer entirely; checkout requires one consistent owning Store. No Market policy change is proposed ([ownership check][address]) | Business + Commerce |

## 5. Minimum controlled pilot proposal — requires approval

The following is a proposed release boundary, not a configuration change or approved business policy:

- **Food only; INR only; one or two vetted real restaurants; one small explicitly accepted delivery area and staffed operating window.** One restaurant per Food cart/order remains unchanged. Store 2/4 are synthetic QA evidence, not automatically enrolled real merchants.
- **One delivery model: PLATFORM with a reviewed provider/Rider configuration.** Do not activate seller/third-party/hybrid economics during the first pilot. Approve the Rider base pay, any subsidy and the fee payer explicitly; existing seeded values are not business approval.
- **Prefer Online prepaid for the initial plan**, conditional on successful Razorpay Test Mode recovery/refund QA and subsequent account/release approval. COD is not an automatic workaround: including it adds collection, remittance, reconciliation and manual-refund gates. Current code offers both payment methods, so a prepaid-only promise needs an approved enforcement mechanism.
- **Manual, evidence-backed seller and Rider payouts**, using the existing settlement foundations after the identified fixes. Use independently verified payee details, one operator plus independent review, a documented payout cadence, held/refundable balances and bank-reference reconciliation. Do not mark PAID merely because a transfer was requested.
- **No promotions initially**, if approved, to reduce funding/reversal combinations. Commission, tax and platform fee settings must still match signed financial/compliance decisions; this is not a recommendation to evade applicable charges or documentation.
- **Explicit customer participation and order/amount limits**, agreed by the pilot owner. A privately distributed APK alone is not proof of a server-enforced invitation/service-area restriction. The reviewed checkout validates address ownership, not delivery-area eligibility.
- **Named Operations/Finance incident owners present during orders**, with a procedure to pause merchant acceptance, stop new orders/collections safely, resolve paid-but-unconfirmed orders and complete obligations already accepted. Disabling discovery alone does not stop legacy checkout.

The discovery dataset is ready for browsing; it is not a full fulfilment fixture. [Phase 4.7B](bazaarilla-phase4-7b-fixture-execution.md) explicitly records Store 4 without pickup coordinates or a new merchant account. Arrival eligibility returns **TARGET_COORDINATES_MISSING** when a target lacks coordinates ([arrival][arrival]). Do not fabricate locations or bypass that protection to make delivery QA pass.

## 6. Recommended execution sequence and engineering impact

1. **Approve the pilot money-flow and scope specification.** Assign financial/compliance/operations owners and accepted delivery/payment combinations. Resolve tax/document issuer, settlement destination, commissions, cash custody, refund responsibility and ambiguous external-transfer outcomes before coding policy-dependent corrections.
2. **Authorize focused financial corrections, preserving the working foundations.** Reproduce F1–F6 in isolated tests; reuse existing services/locks/ledger APIs. No replacement payout system or Home redesign is indicated.
3. **Prepare separate authorised commerce QA fixtures.** Realistic permitted pickup/delivery coordinates, verified merchant operator and Rider, inventory, signed Test Mode webhook route and approved account. Existing discovery fixtures alone do not satisfy these requirements.
4. **Run the controlled end-to-end suite below.** Include Admin/seller and Rider clients, external Test Mode, both completion paths and complete ledger reconciliation. Record exact artifacts and expected amounts.
5. **Conduct a Finance/Operations rehearsal.** Produce merchant/Rider statements, simulate/manual-track payouts and refunds with approved references, rehearse an uncertain transfer and unmatched payment. Any actual external movement needs separate explicit authorization.
6. **Prepare the pilot release/deployment and monitoring baseline.** Follow existing runbooks, test release binaries, validate migration compatibility/restore and define rollback that preserves collected funds and outstanding liabilities.
7. **Independent release review.** All P0 rows require evidence or a specifically approved enforceable exclusion. Only then approve a bounded real-customer launch; do not infer approval from this assessment.

Code-supported effort sizing is relative, not a delivery-date estimate:

| Work | Likely scope from current code | Estimate boundary |
|---|---|---|
| Completion hook F1 | **Small localized backend change**, existing hook plus PostgreSQL path/replay tests | Includes checking all completion paths, not simply adding an untested call |
| Refund responsibility F2/F4 | **Medium cross-ledger correction**, refund calculation + seller/delivery lifecycle + regression matrix | Policy-dependent; cannot size historical reconciliation until affected data is assessed |
| Rider payout source/UI F3 | **Medium backend/Admin/Rider integration**, existing tables/routes/UI available | Canonical source and payout-evidence contract must be agreed first |
| Payment recovery/concurrency F6 | **Medium to larger integration work**, existing provider fetch, locks and webhook code reusable | Provider behavior and late-capture policy must be reproduced; external access time unknown |
| Seller manual payout operations | Existing batch/API/UI mostly reusable; uncertain-transfer guard may need a targeted change | Destination checks, external bank workflow and reconciliation are operational work, not proven by code tests |
| Revenue reconciliation | Existing snapshot query/Admin page reusable; lifecycle/currency/refund semantics need correction or explicit exclusion | Not a full accounting-system estimate |
| Legal/tax and real deployment | **Not estimable from source alone** | Business, professional review and infrastructure/provider inputs are missing |

No calendar estimate or total person-day claim is justified before those decisions and reproductions.

## 7. Required end-to-end acceptance tests — future authorized work

All financial test actions below remain **unexecuted in this assessment**.

| Case | Required acceptance evidence |
|---|---|
| 1. Customer checkout | Classified dish → existing Details/customization → Food Cart → selected owned address → preview/final; merchant, currency, variant, stock, delivery coordinates, price-change conflict and totals consistent |
| 2. Test Mode success | Correct approved Test key/provider order, signature and captured amount/currency; exactly one SUCCESS payment and correct confirmed merchant order |
| 3. Failure/cancel/interruption | Failed/cancelled SDK, lost callback, process death and lost checkout response; recovery finds actual provider/order state without duplicate order/collection |
| 4. Webhook/concurrency | Actual signed capture/refund delivery, retry, duplicate/out-of-order events, SDK/webhook races, invalid signature and wrong correlation; no duplicate side effects |
| 5. Late capture | Cancel locally before provider capture becomes known; no confirmed cancelled order, stranded funds or duplicate refund; authoritative investigation/reconciliation path demonstrated |
| 6. Merchant operations | Real manager accepts/rejects/prepares; staff/other-store/revoked membership denied; closure/stock change immediately blocks unsupported ordering |
| 7. Rider handoff | Approved/verified Rider, matching immutable provider, real permitted GPS/arrival/dwell/PIN, rejection/reassignment and safe Admin exception; existing full and legacy completion paths produce identical intended finance outcomes |
| 8. Seller ledger | Merchandise/promotion/commission/delivery owner snapshots reconcile; delivered+paid+hold eligibility, duplicate replay and signed balance verified |
| 9. Rider/provider ledger | Gross − fees = net, one correct recipient payable; no duplicate seller/provider/Rider delivery entitlement; subsidy/margin fully explained |
| 10. Seller payouts | READY/PROCESSING/PAID, duplicate create, failed/cancel release, external-reference matching, refund before/during/after payout and uncertain transfer controls |
| 11. Rider payout visibility | Admin recorded payout is visible with the same amount/currency/status/reference in the authoritative Rider view; no gross/net misrepresentation |
| 12. Refund matrix | Merchandise-only, delivery-only, tax/platform fee and mixed partials; full after partial; platform/seller/provider responsibility; unpaid/paid/in-payout cases; cumulative cap and replay correctness |
| 13. COD, only if included | Seller/third-party COD rejected at preview/final consistently; cash collected only through authorized process, no double online/cash collection; Admin confirmation, physical custody/remittance, customer manual refund and Rider outstanding balance reconcile |
| 14. Per-order/bank reconciliation | Captures minus customer refunds/provider charges reconcile to bank movements and seller/Rider/provider liabilities, fees, tax holding and platform contribution. All currency groups remain separate |
| 15. Customer receipt/support | Correct immutable receipt/required approved documents, order/payment/refund history, issue creation/escalation and consistent customer/Admin/seller views |
| 16. Release/incident | Minified signed Customer/Rider apps against approved HTTPS backend, no QA keys/URLs/Sandbox controls; real push/polling operational workflow, offline recovery, payment outage, merchant pause and tested backup/rollback |

Keep the completed discovery exercise as regression evidence; extend it only where finance changes touch navigation/state. Tests of actual external transactions must be separately approved and use Test Mode first.

## 8. Deployment, monitoring and daily controls

Existing foundations should be reused: [backend release checklist][release], [runtime/health][runtime], [observability][observability], [Customer release build][android-release]. Source configuration is not evidence that the following are deployed:

- Compatible immutable artifacts and manifests for all four clients/services; expected Flyway history/checksums; serialized approved migrations and restore-tested private backups. No Flyway repair or synthetic QA database reuse as a launch shortcut.
- Stable HTTPS origins and secure backend/Admin ingress; protected provider/JWT/webhook secrets, release signing, proper callback/webhook reachability, safe seed/reset/Sandbox settings and explicit discovery rollout approval.
- Monitored health/readiness, 5xx/latency/auth failures, pool pressure and Android crashes. Customer Crashlytics is configured for release, but upload/collection and operational access still need validation. The older observability doc explicitly lacks a deployed external metrics/alert pipeline; it should not be read as current certification of monitoring.
- Finance alerts/queues for captured-but-unconfirmed, refund pending/failed, unmatched provider events/bank transfers, available-but-unpaid seller balances, missing delivery payables, processing payouts, negative balances and COD outstanding. Existing generic health and a revenue tile do not prove these controls.
- A complete daily reconciliation, secure evidence retention and a named on-call decision maker. Manual controls can support a tiny pilot only if every financial record is included, documented and reviewed.

## 9. Existing automated evidence and assessment checks

Read-only inspection of retained backend `target/surefire-reports/TEST-*.xml` found these existing results. **They were not run by this task**, do not certify the present dirty working tree, and do not replace real provider/client QA:

| Existing suite | Recorded tests | Failures / errors / skipped |
|---|---:|---|
| SellerSettlementPostgresqlIntegrationTest | 11 | 0 / 0 / 0 |
| SellerSettlementCalculationServiceTest | 4 | 0 / 0 / 0 |
| DeliveryEconomicsPostgresqlIntegrationTest | 5 | 0 / 0 / 0 |
| SupportPartialRefundPostgresqlIntegrationTest | 11 | 0 / 0 / 0 |
| RiderDeliveryPostgresqlIntegrationTest | 10 | 0 / 0 / 0 |
| SellerOnboardingPostgresqlIntegrationTest | 6 | 0 / 0 / 0 |
| RazorpayPaymentServiceTest | 4 | 0 / 0 / 0 |
| PaymentWebhookServiceTest | 8 | 0 / 0 / 0 |
| RefundServiceTest | 6 | 0 / 0 / 0 |
| CheckoutAddressIntegrationTest | 6 | 0 / 0 / 0 |

The selected historical artifacts contain **71 recorded tests** in total. This is a selected subset, not a fresh full-suite count. Admin [settlement tests][admin-tests] and Rider API/action tests exist; their source was inspected without claiming a new successful run. In particular, the delivery-economics tests call the economics service directly; that is not proof that the modern Rider delivery endpoint invokes it.

Executed assessment checks: current Git status/branch/HEAD, targeted source/SQL/test/report reads, retained XML inspection, local anonymous disabled-capability GET, source-location/link checks and repository file-hash preservation comparison. No new JVM, device, Maven, Gradle, Admin browser or Rider app tests were run. No database connection/write or external payment request was made.

## 10. Decision

**NO-GO for a real-customer pilot until the P0 gates close.** The most useful next task is a separately approved, narrowly scoped financial-lifecycle correction/reproduction phase for F1–F6, preceded by policy sign-off where behavior is ambiguous. Preserve the completed discovery and existing settlement foundations.

Automatic bank payouts, broader taxonomy, Market multi-store checkout and third-party/hybrid delivery expansion can wait. **Correct seller/Rider liabilities, refunds, trustworthy manual payouts, external Test Mode QA and operational reconciliation cannot.**

This report is the only repository change from the assessment. Discovery remains disabled; no services, source, configuration, accounts, database records, orders, payments, payouts or settlements were modified. No commit or push was created. Stop after the assessment; no release authorization is implied.

[checkout]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/CheckoutService.java:157
[address]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/CheckoutService.java:395
[android-payment]: /home/amit/AndroidStudioProjects/thinking/2026/Aug/Aug-03/OrderApplication-e2f-u1-delivery-economics/feature-payment/src/main/java/com/thinking/orderapplication/ui/payment/PaymentViewModel.kt:105
[sdk]: /home/amit/AndroidStudioProjects/thinking/2026/Aug/Aug-03/OrderApplication-e2f-u1-delivery-economics/app-customer/src/main/java/com/thinking/customerorder/dev/CustomerMainActivity.kt:30
[provider]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/payment/RazorpayPaymentProvider.java:23
[payment]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PaymentService.java:99
[status]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PaymentService.java:272
[webhook-controller]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/payment/RazorpayWebhookController.java:13
[webhook]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PaymentWebhookService.java:85
[refund]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/RefundService.java:36
[partial]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PartialRefundService.java:49
[seller-refunds]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerSettlementLifecycleService.java:118
[capture]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:43
[cod]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PaymentService.java:158
[cash]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:422
[seller-calc]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerSettlementCalculationService.java:16
[seller-life]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerSettlementLifecycleService.java:47
[seller-query]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerSettlementQueryService.java:50
[seller-tests]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/test/java/com/amit/orderbackend/service/SellerSettlementPostgresqlIntegrationTest.java:44
[payout]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PayoutService.java:38
[admin-seller]: /home/amit/IdeaProjects/Admin/Oct/Oct-7/src/pages/SettlementsPage.tsx:7
[seller-ui]: /home/amit/IdeaProjects/Admin/Oct/Oct-7/src/pages/StoreOperatorSettlementsPage.tsx:9
[rider-api]: /home/amit/AndroidStudioProjects/thinking/Rider/BazaarillaRider-e2f-u1/app/src/main/java/com/orangejumbo/bazaarilla/rider/data/RiderApi.kt:26
[arrival]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/RiderArrivalService.java:76
[operational]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:340
[rider-tests]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/test/java/com/amit/orderbackend/service/RiderDeliveryPostgresqlIntegrationTest.java:195
[completion]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:489
[delivery-ledger]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:128
[rider-money]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/RiderOperationsService.java:113
[economics-tests]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/test/java/com/amit/orderbackend/service/DeliveryEconomicsPostgresqlIntegrationTest.java:43
[financial]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/FinancialCalculationService.java:37
[receipt]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/entity/Order.java:494
[financial-ui]: /home/amit/IdeaProjects/Admin/Oct/Oct-7/src/pages/FinancialSettingsPage.tsx:60
[onboarding]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SellerApplicationService.java:187
[onboard-tests]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/test/java/com/amit/orderbackend/service/SellerOnboardingPostgresqlIntegrationTest.java:1
[admin-settlements]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/controller/AdminSettlementController.java:14
[admin-economics]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/controller/AdminDeliveryEconomicsController.java:12
[revenue]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:332
[release]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/docs/production-release-checklist.md:1
[runtime]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/docs/production-runtime.md:31
[observability]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/docs/observability.md:26
[android-release]: /home/amit/AndroidStudioProjects/thinking/2026/Aug/Aug-03/OrderApplication-e2f-u1-delivery-economics/app-customer/build.gradle.kts:14
[policy]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:379
[delivery-schema]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/resources/db/migration/V25__flexible_delivery_economics.sql:31
[seller-schema]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/resources/db/migration/V14__seller_settlements_and_payouts.sql:50
[rider-actions]: /home/amit/AndroidStudioProjects/thinking/Rider/BazaarillaRider-e2f-u1/app/src/main/java/com/orangejumbo/bazaarilla/rider/ui/Screens.kt:449
[dispatch]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:326
[fallback]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryAssignmentService.java:600
[shipment]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/ShipmentService.java:139
[delivery-refund]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:189
[partial-tests]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/test/java/com/amit/orderbackend/service/SupportPartialRefundPostgresqlIntegrationTest.java:38
[delivery-transition]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:319
[rider-screen]: /home/amit/AndroidStudioProjects/thinking/Rider/BazaarillaRider-e2f-u1/app/src/main/java/com/orangejumbo/bazaarilla/rider/ui/Screens.kt:514
[admin-delivery]: /home/amit/IdeaProjects/Admin/Oct/Oct-7/src/pages/DeliverySettlementsPage.tsx:6
[delivery-summary]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/DeliveryEconomicsService.java:299
[admin-revenue]: /home/amit/IdeaProjects/Admin/Oct/Oct-7/src/pages/PlatformRevenuePage.tsx:6
[cancel]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/OrderService.java:394
[payment-locks]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/repository/PaymentRepository.java:30
[settlement-config]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/SettlementConfigurationService.java:16
[platform-config]: /home/amit/IdeaProjects/BE/Oct/Oct-07/Order-BE/src/main/java/com/amit/orderbackend/service/PlatformFinancialConfigService.java:39
[admin-tests]: /home/amit/IdeaProjects/Admin/Oct/Oct-7/src/test/settlements.test.tsx:16
