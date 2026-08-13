# FoodNest account deletion engineering behavior

FoodNest deletes one shared authenticated customer identity for both FOOD and MARKET.
The in-app flow calls only `DELETE /api/users/me` after explicit consequences and
current-password confirmation.

On a successful backend transaction:

- the User identity and password hash are hard-deleted;
- all addresses, FOOD/MARKET carts and cart items, wishlist/items, and reviews are deleted;
- orders, items, status history, payments, and shipments remain as detached transaction records;
- terminal (`DELIVERED` or `CANCELLED`) orders immediately redact their shipping-address
  snapshot and delivery instructions;
- active (`CREATED`, `CONFIRMED`, or `SHIPPED`) orders temporarily retain shipping and
  delivery-instruction fields needed for fulfillment, subject to a future owner/legal
  retention and post-fulfillment redaction policy;
- retained orders have no User association and are never re-linked by email or phone;
- the same email/phone can register a new User ID with no inherited history.

After HTTP success, or a protected 401 such as a lost deletion response, Android clears
the JWT, pending payment IDs, active channel, and protected navigation state. Ordinary
logout remains a token-only operation.

This document records implemented engineering behavior, not legal retention advice.
The public authenticated deletion/request page and final privacy/Data Safety wording
remain future B3/B4 work.
