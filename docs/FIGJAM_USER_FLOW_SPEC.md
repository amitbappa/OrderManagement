# Task: Create FigJam User Flow From Existing Android App

## Objective

Create a complete **FigJam user-flow board** for the existing Bazaarilla / Order Management Android application.

The user flow must be based on the **actual implemented Android application**, not on imagined or redesigned screens.

Every important step in the flow must include the **real application screen/screenshot** so the FigJam board can later be used for:

- UI/UX review
- identifying missing screens
- planning UI changes
- discussing navigation
- product planning
- developer reference
- future redesign work

The final result should be an **editable FigJam board/file**, not only a static flowchart image.

---

# 1. Source of Truth

Use the existing Android Order Management application as the source of truth.

Inspect:

- Existing Android screens
- Navigation
- Bottom navigation
- Top-level Food / Market navigation
- Search
- Category navigation
- Restaurant/store pages
- Product/menu pages
- Cart
- Checkout
- Address
- Payment
- Order placement
- Order tracking
- Order history
- Profile/account
- Offers/promotions
- Advertisement placements
- Empty/error/loading states where important

Do NOT redesign the application as part of this task.

Do NOT modify Android code.

This task is documentation and user-flow mapping only.

---

# 2. Real Screens

The FigJam flow must contain **real screenshots of the Android application**.

For every significant screen:

1. Capture/use the real screen.
2. Place the screenshot inside the appropriate FigJam flow node.
3. Add the screen name above or below it.
4. Connect it to the previous and next screens.
5. Label the user action responsible for navigation.

Example:

Home Screen  
[REAL APP SCREENSHOT]

↓ Tap "Food"

Restaurant List  
[REAL APP SCREENSHOT]

↓ Select Restaurant

Restaurant Details/Menu  
[REAL APP SCREENSHOT]

---

# 3. Main User Flow Structure

Create one master board:

**Bazaarilla — Customer Android App User Flow**

Organize the board into clearly separated sections.

## A. App Entry

- Splash
- Authentication/Login
- OTP if applicable
- Location permission
- Select/change delivery address
- Home

---

## B. Home

Document the actual Home screen.

Include:

- Delivery address
- Search
- Main horizontally scrollable service/category navigation
- Food
- Market
- Promotional banners
- Sponsored/advertisement cards
- Recommended content
- Categories
- Bottom navigation

Show where each important element leads.

---

# 4. Food Flow

Create a dedicated Food flow.

Example:

Home

→ Food

→ Food categories

→ Restaurant list

→ Restaurant details/menu

→ Menu category

→ Item

→ Add to cart

→ Cart

→ Checkout

→ Address

→ Payment

→ Place order

→ Order confirmation

→ Order tracking

→ Delivered

Important Food rule:

**Users must not mix items from different restaurants in the same restaurant order.**

If the user already has items from Restaurant A and attempts to add an item from Restaurant B, represent the actual confirmation/change-cart flow if implemented.

---

# 5. Market / Grocery Flow

Create a separate Market flow.

Example:

Home

→ Market

→ Market categories

→ Store/Product discovery

→ Product details

→ Add to cart

→ Continue shopping

→ Cart

→ Checkout

→ Address

→ Payment

→ Order

Document the actual application's behavior regarding multiple stores.

If the current implementation allows products from several stores, show that flow.

If it does not, document the actual current restriction rather than assuming behavior.

---

# 6. Global Search Flow

Document search separately because search can be entered from Home.

Show:

Home

→ Search

→ Search query

→ Search results

Then possible result types:

- Restaurant
- Store
- Food item
- Grocery/product
- Category

Show what happens after selecting each supported result type.

For example:

Search  
├── Restaurant → Restaurant menu  
├── Food → Restaurant/menu item  
├── Store → Store page  
└── Product → Product detail

Use only result types that actually exist in the application.

---

# 7. Category Navigation

Document the horizontal category/service navigation.

Example:

Home

→ Food

→ Grocery

→ Vegetables

→ Fruits

→ Meat

→ Fish

→ etc.

Use the actual categories available in the application.

Include the Material/Lucide/custom category icons where they are actually part of the interface.

---

# 8. Advertisement / Sponsored Content

Identify promotional areas separately.

For example:

Sponsored Restaurant Card  
[REAL SCREENSHOT]

Label it:

**Sponsored / Paid Advertisement**

Show what happens when the user taps it.

Example:

Home Advertisement

→ Sponsored Restaurant

→ Restaurant/Menu

Do not confuse advertisements with normal recommendations.

---

# 9. Cart Flow

Document all relevant cart states.

Include, where implemented:

- Empty cart
- Add item
- Increase quantity
- Decrease quantity
- Remove item
- Restaurant/store conflict
- Coupon
- Delivery fee
- Taxes
- Pricing summary
- Proceed to checkout

Use actual screenshots.

---

# 10. Checkout Flow

Map the complete checkout journey.

Example:

Cart

→ Delivery Address

→ Add/Edit Address

→ Delivery options

→ Payment method

→ Order summary

→ Place order

→ Processing

→ Success / Failure

---

# 11. Orders

Document:

- Current orders
- Order details
- Order status
- Rider/driver information
- Tracking if implemented
- Cancel order
- Completed orders
- Previous/order history
- Reorder if supported

Example status flow:

Order Placed

→ Confirmed

→ Preparing

→ Ready

→ Picked Up

→ Out for Delivery

→ Delivered

Use the application's actual states.

---

# 12. Profile / Account

Document navigation for:

- Profile
- Saved addresses
- Order history
- Payment methods if available
- Notifications
- Help/support
- Terms
- Privacy
- Logout

---

# 13. Bottom Navigation

Document every bottom-navigation destination.

For each tab:

- Show real screenshot
- Show destination
- Show major child flows

If bottom navigation auto-hides when scrolling in long lists, document that behavior as an annotation.

Example:

**Interaction note:** Bottom navigation hides while scrolling downward and returns while scrolling upward.

Only include this if implemented or explicitly planned.

---

# 14. Decision Nodes

Use decision diamonds for logic rather than screenshots.

Examples:

◇ Logged in?

Yes → Home  
No → Login

◇ Delivery address available?

Yes → Continue  
No → Select Address

◇ Restaurant cart already contains items?

Same restaurant → Add item

Different restaurant → Show confirmation / replace cart

◇ Payment successful?

Yes → Order confirmation

No → Payment error / retry

---

# 15. Flow Connector Labels

Do not leave arrows unexplained where the transition is not obvious.

Use labels such as:

- Tap
- Select
- Search
- Add to cart
- Continue
- Checkout
- Confirm
- Back
- Change address
- Place order
- Retry
- Cancel

---

# 16. FigJam Visual Organization

Use separate sections/frames:

1. Entry / Authentication
2. Home
3. Food
4. Market
5. Search
6. Cart
7. Checkout
8. Orders
9. Profile
10. Error / Edge Cases

Keep the primary journey flowing mainly **left → right**.

Secondary/exception flows can branch vertically.

Avoid crossing connector lines wherever possible.

---

# 17. Color Convention

Use a consistent visual language.

Suggested:

- App screen nodes — normal FigJam card/frame
- User actions — connector labels
- Decision — diamond
- Backend/system action — system node
- Success state — success indicator
- Error state — error indicator
- Optional/secondary flow — dashed connector
- Advertisement — clearly labelled Sponsored/Ad

Do not overdecorate the diagram.

The real Android screens should remain the most visually important elements.

---

# 18. Screen Naming

Give every screen a unique identifier.

Example:

CUS-001 Splash  
CUS-002 Login  
CUS-003 Location  
CUS-004 Home  
FOOD-001 Restaurant List  
FOOD-002 Restaurant Details  
FOOD-003 Item Details  
CART-001 Cart  
CHK-001 Address  
CHK-002 Payment  
ORD-001 Order Confirmation  
ORD-002 Order Tracking  
PRO-001 Profile

Use these IDs in annotations so developers/designers can reference screens easily.

---

# 19. Annotation for Each Screen

Where useful, add a small annotation containing:

**Screen ID:** FOOD-002  
**Screen:** Restaurant Details  
**Entry:** Restaurant List  
**Primary actions:** Category selection, item selection, add to cart  
**Exit:** Cart / Back  
**Notes:** Single restaurant cart restriction

Keep annotations concise.

---

# 20. Current vs Planned Behavior

Very important:

Do not mix implemented behavior and proposed UX changes.

If a planned change needs to be shown, label it explicitly:

**CURRENT**

or

**PROPOSED**

Example:

CURRENT:
Food and Market displayed as two separate options.

PROPOSED:
Scrollable service/category navigation with Food selected by default.

This makes the FigJam board useful for future development.

---

# 21. Screenshot Quality

Screens should be:

- Clearly readable
- Correct aspect ratio
- Not stretched
- Consistent approximate size
- Cropped to the actual device screen
- Free of unnecessary desktop/browser area

Do not recreate existing Android screens manually when the real screen is available.

---

# 22. FigJam Deliverable

Primary deliverable:

**Bazaarilla-Android-User-Flow.fig / editable FigJam board**

The user should be able to open the board in FigJam and continue working on it.

The screenshots, connectors, labels, frames, decisions, and annotations should remain editable wherever FigJam permits.

If direct creation/export of a native FigJam file is technically unavailable, provide the closest editable FigJam-compatible format, preferably:

**Bazaarilla-Android-User-Flow.svg**

The SVG must:

- contain the complete flow
- embed/reference the real screenshots correctly
- preserve high resolution
- import correctly into FigJam
- use clear flow connectors and labels

Also provide a PDF only as an optional reference/export, not as the main working artifact.

---

# 23. Deliverables

Produce:

1. **Editable FigJam user-flow board**
2. **Real Android screens embedded in the board**
3. **Master customer user flow**
4. **Food flow**
5. **Market/Grocery flow**
6. **Search flow**
7. **Cart + Checkout flow**
8. **Order/Tracking flow**
9. **Profile flow**
10. **Important error/decision flows**
11. **Current vs Proposed annotations where applicable**
12. Optional PDF overview for easy review

Suggested board/file name:

**Bazaarilla – Android Customer App – Complete User Flow**

---

# 24. Acceptance Criteria

The task is complete only when:

- Real Android screens are used.
- Every major screen is represented.
- Main navigation is understandable without looking at the source code.
- Food and Market flows are clearly separated.
- Search relationships are visible.
- Cart and checkout are completely mapped.
- Order lifecycle is visible.
- Important decision points are represented.
- Advertisement/sponsored areas are identified.
- Every major connector explains the action.
- Screen IDs are assigned consistently.
- Current and proposed behavior are not confused.
- The resulting board can be opened/imported into FigJam and used as a working UX/product document.
- The user can move through the board and understand how the existing Android application works from launch through order completion.

# Final Goal

The final FigJam board should act as a **visual map of the entire existing Bazaarilla Android customer application**, combining:

**Real UI Screens + Navigation + User Actions + Decisions + Business Rules**

so it can become the reference document for the next stage of Bazaarilla UI/UX and development work.