# Customer Android identity

The intended long-lived Customer application ID is `com.creativemind.woodenapple`.
It is distinct from the Kotlin/Android namespace, which remains
`com.thinking.customerorder.dev`; changing an application ID does not require a
source-package rename.

The current display name is **FoodNest**. Branding and the display name may be
changed in a later release; the application ID must be treated as stable.

Food (`com.thinking.foodorder`) and Market (`com.thinking.marketorder`) remain
fixed-channel QA/regression targets. Customer remains a selectable FOOD/MARKET
target.

Changing away from the previous unpublished provisional package creates a new
Android application sandbox. Authentication DataStore, the persisted active
channel, and preferences from `com.thinking.customerorder.dev` are not migrated.

Customer uses its owner-supplied Firebase Android registration for exactly
`com.creativemind.woodenapple`. Crashlytics collection is disabled in debug and
enabled in release; normal validation keeps mapping upload disabled. This does
not imply Google Play registration, signing, or publication.
