# Bazaarilla Customer Android instructions

Before implementation, start with [PROJECT_STATUS.md](https://github.com/amitbappa/Order-Backend/blob/master/docs/project/PROJECT_STATUS.md) in **Order-Backend**. Use the shared `docs/project/` directory in the Order-Backend checkout, normally `~/IdeaProjects/Nov-30/BE/docs/project/` on the desktop. If the checkout is absent or on an older branch, use upstream `master` or the local `origin/master` ref. The Backend [AGENTS.md](https://github.com/amitbappa/Order-Backend/blob/master/AGENTS.md) defines the cross-repository maintenance workflow.

Read `PROJECT_STATUS.md`, `BUSINESS_RULES.md`, and `ARCHITECTURE.md` first. Read `COMMERCIAL_COMPLIANCE.md` for product eligibility, `FINANCIAL_RULES.md` for checkout, payment, refund and billing, and `DEPLOYMENT_RUNBOOK.md` for release and edge behavior. Check `DECISION_LOG.md` and `NEXT_TASKS.md` for approved scope and open work.

- Identify affected targets among combined FoodNest, fixed FOOD, and fixed MARKET. Keep explicit channel context and account-local state across cart, checkout, and navigation. Use authoritative Backend amounts, status, and eligibility for UI actions.
- Follow the published [test gate](docs/testing.md), [CI](docs/ci.md), and [environment guide](docs/environments.md). Report JVM, device, build, signing, and demo evidence at their actual scope. Preserve owner-local IDE and signing files.
- After an approved implementation, merge, or deployment, update the owning document and `PROJECT_STATUS.md` in Order-Backend, with the corresponding PR, revision, verification scope, or deployment evidence. Use a companion Backend documentation change when needed. Keep shared policy in the knowledge base and keep credentials and protected data out of docs.
