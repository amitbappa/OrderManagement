# FoodNest engineering data inventory

> **ENGINEERING DATA INVENTORY**
>
> **NOT FINAL LEGAL PRIVACY POLICY**
>
> **NOT FINAL GOOGLE PLAY DATA SAFETY DECLARATION**

This document records engineering facts for `com.creativemind.woodenapple`.
Whether data is legally “collected” or “shared,” the lawful basis, and retention
periods require owner and privacy/legal approval.

## Evidence classifications

- **CODE-OBSERVED**: Android source or packaged configuration establishes it.
- **BACKEND-OBSERVED**: backend source, schema, or tests establish it.
- **SDK-OBSERVED**: integrated SDK behavior and its official documentation establish it.
- **OWNER/LEGAL/OPERATIONAL DECISION REQUIRED**: engineering cannot decide it.

## Data and lifecycle map

| Category | Technical purpose and storage | Account-deletion behavior |
|---|---|---|
| Name, email, phone, password hash, user ID/role | Account registration, authentication and shared profile; `users`. Passwords are BCrypt hashes and Android does not persist passwords. | User row and password hash are deleted. Email/phone may register a new, unrelated User ID. |
| JWT | `auth` Preferences DataStore; bearer authentication. Backend reloads the User on protected requests. | Cleared locally; deleted identity makes old JWT unauthorized. Excluded from cloud backup and device transfer. |
| Addresses | Recipient/name, phone, address lines, city/state/postal code/country/type; `addresses`; checkout/fulfilment. | Address rows are deleted. |
| Order shipping snapshot and instructions | Copied to `orders`, independent of live Address; needed for fulfilment. Instructions are user-entered free text. | Orders detach from User. Already-terminal orders redact all shipping fields/instructions. Active detached orders retain them only while nonterminal; transition to `DELIVERED` or `CANCELLED` atomically redacts them. |
| FOOD/MARKET carts | Product, variant, quantity and pricing selection; `carts`, `cart_items`. | Both channel carts/items are deleted. |
| Wishlist | Product, selected variant and timestamp; `wishlists`, `wishlist_items`. | Deleted. |
| Orders | Identity/number, channel, store/snapshots, status, totals and timestamps; `orders`. | Retained and detached. Customer APIs require matching non-null User ownership; later same-email registration cannot inherit history. |
| Order items | Product/variant references and snapshots, quantity, price/options/totals; `order_items`. | Retained with detached Order. |
| Status history | Order status and timestamp; `order_status_history`. | Retained, including normal terminal transition history. |
| Payment | Order reference, amount, currency, SANDBOX method/status and timestamps; `payment`. Real provider is not integrated. | Retained with detached Order. Android `payment_session` pending IDs are cleared and excluded from backup/transfer. |
| Shipment | Carrier/tracking and shipment timestamps; `shipments`; no separate customer-address copy. | Retained with detached Order. |
| Reviews | Rating, optional free-text comment, product, author relation and timestamps; `reviews`. | Deleted. |
| Active commerce channel | FOOD/MARKET preference in `active_order_channel` DataStore. | Cleared and excluded from backup/transfer. |
| Browsing/search history | No user-linked browsing, recommendation, or persisted search-history implementation detected. | Not applicable. |
| Device location, contacts, camera/media, microphone, SMS/call logs | No corresponding FoodNest permission/product integration detected. Typed delivery addresses are not device location. | Not applicable. |
| Crash diagnostics | **SDK-OBSERVED:** Firebase Crashlytics in release; debug collection off; Analytics absent; no app user IDs or deliberate PII custom keys/logs. SDK diagnostic/device/session data can be sent to Google. | No per-account SDK-history deletion operation exists in app code; disclosure and retention require owner/legal review. |

## Android local storage and backup

FoodNest keeps `android:allowBackup="true"` for narrowly scoped backup rather
than disabling all backup. Both supported Android rule formats exclude these
Preferences DataStore files from cloud backup and device-to-device transfer:

- `files/datastore/auth.preferences_pb`
- `files/datastore/payment_session.preferences_pb`
- `files/datastore/active_order_channel.preferences_pb`

This prevents reinstall/new-device restore from reintroducing an old JWT,
pending payment identity, or deleted-account channel context. No Room database
or other product-owned persistent account store was detected. SavedState and
in-memory feature state are removed with the protected navigation root.

## Backend deletion transaction

The authenticated, password-confirmed lifecycle runs atomically:

- **DELETE:** User, Addresses, FOOD/MARKET carts and items, Wishlist and items, Reviews.
- **DETACH/RETAIN:** Orders, OrderItems, OrderStatusHistory, Payment, Shipment.
- **REDACT:** detached terminal-order shipping name, phone, address lines,
  city, state, postal code, country, and delivery instructions.
- **TEMPORARILY RETAIN FOR FULFILMENT:** the same snapshot on detached active
  `CREATED`, `CONFIRMED`, or `SHIPPED` orders. The central order status boundary
  redacts it when the order later reaches `DELIVERED` or `CANCELLED`.

The redaction rule is deletion-specific: an ordinary customer's terminal order
keeps its current order-history snapshot while it remains owned by that User.
No transaction record is deleted by post-terminal redaction.

## Preliminary engineering purpose map

- Account identity/JWT: account management, authentication, security.
- Address and active order snapshot: checkout and order fulfilment.
- Cart/wishlist/catalog: app functionality.
- Orders/items/status/payment/shipment: transaction and fulfilment operation.
- Reviews: user-requested product feedback.
- Crashlytics: diagnostics and stability.

These are engineering purposes, not final Google Play Data Safety answers.

## Decisions still required

- **OWNER/LEGAL:** retention periods and lawful basis for detached Orders,
  OrderItems, Payment, Shipment and status history.
- **OWNER/LEGAL/OPERATIONAL:** how long fulfilment data may remain on active
  detached orders, including stalled orders.
- **OPERATIONAL/LEGAL:** production database backup, log, infrastructure
  monitoring, and Crashlytics retention/deletion policies.
- **OWNER/LEGAL:** final Privacy Policy, Data Safety declarations, public
  deletion resource, support/privacy contacts, jurisdiction and any exceptions.
- **OWNER/BUSINESS:** COD versus a future payment provider. Re-audit data flows
  when a real provider is selected.

No duration is defined here. This document supplies verified engineering facts
for later owner and legal/privacy review.
