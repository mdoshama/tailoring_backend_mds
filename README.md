# MDs Bespoke Tailor — Backend

Spring Boot 4 (Java 25) API for the public MDs Bespoke Tailor storefront.

## Run locally

1. `cp .env.example .env` and set `DB_PASSWORD` (skip if `.env` already exists).
2. Start PostgreSQL: `docker compose up -d`
   (or Homebrew Postgres: `brew services start postgresql@18` then `./scripts/create-local-db.sh`).
3. Run: `./mvnw spring-boot:run` (profile `local` is the default).
4. Check: `curl http://localhost:8080/api/v1/public/status` → `{"status":"ok"}`

## Profiles

| Profile | Use | Config |
| --- | --- | --- |
| `local` (default) | Development | `application-local.yaml` + `.env` |
| `prod` | Production | `application-prod.yaml`, all values from env vars |

Production env vars: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
`APP_CORS_ALLOWED_ORIGINS` (comma-separated), `APP_PUBLIC_URL`, `MAIL_FROM` and the `SPRING_MAIL_*` values, optional
`PORT`, `DB_POOL_SIZE`.

**Going live.** `Dockerfile` builds the API; `deploy/docker-compose.prod.yml` starts the whole site (shop, API,
database, HTTPS) on one server. Follow [`deploy/DEPLOY.md`](deploy/DEPLOY.md). At start-up in production the log
says, on lines beginning `Live site check:`, anything still missing (email, site address, photo storage).

## Security baseline

- Deny by default: only `/api/v1/public/**` and `/actuator/health|info` are open.
- Stateless, no HTTP Basic/form login; strict security headers (CSP, HSTS, frame deny, no-referrer).
- CORS restricted to configured origins.
- Errors returned as RFC 9457 problem JSON; no stack traces or internals.
- Request id on every response (`X-Request-Id`) and log line.
- Schema owned by Flyway (`src/main/resources/db/migration`); Hibernate only validates.
- UUID primary keys, optimistic locking via `BaseEntity`.
- Secrets only in env vars / git-ignored `.env`.

## Admin portal and catalogue

Staff manage brands, cloths, linings and buttons (with photos and prices) in the admin portal at `/admin`
of the Angular app. Customers see only the items staff have switched on, through
`GET /api/v1/public/catalogue`.

**First admin account.** There is no public sign-up. On first start, if no admin exists, the app creates one
from `ADMIN_EMAIL` and `ADMIN_PASSWORD` (at least 12 characters; locally these are in the git-ignored `.env`).
After the account exists, remove `ADMIN_PASSWORD` from the environment. In production, set both as secrets.

**How it is protected.**
- Everything under `/api/v1/admin/**` needs the ADMIN role; everything else is denied unless listed.
- Sign-in sets an HttpOnly, SameSite=Strict cookie (`MDS_SESSION`, Secure in production) holding a random 256-bit
  token. The server keeps only its SHA-256 hash, in the `auth_session` table, so sessions survive a restart and a
  copy of the database cannot be used to sign in.
- Staff stay signed in for 7 days, or until 24 hours pass without use; customers for 90 days, or 30 without use
  (`STAFF_SESSION_IDLE`, `STAFF_SESSION_MAX`, `CUSTOMER_SESSION_IDLE`, `CUSTOMER_SESSION_MAX`, written `12h`, `7d`).
- Changing a password signs that account out everywhere else; an admin resetting a password or switching an
  account off signs it out everywhere. `POST /api/v1/admin/auth/logout-others` does the same on request.
- State-changing calls need a CSRF token (the Angular app sends it automatically).
- 5 wrong passwords lock the address and the account for 15 minutes. Failures all give the same message.
- Deploy the API and the app on the same site (the app proxies `/api`), because the cookies are SameSite=Strict.

**Pictures.** Uploads must be JPEG or PNG (checked by content, not file name), at most 8 MB and 36 megapixels.
Every picture is decoded and re-encoded as a JPEG (max 2000 px, plus a 480 px thumbnail), which removes EXIF/GPS data
and anything hidden in the file. Files are named by random id and stored in `MEDIA_DIR` (default `./uploads`).
In production, point `MEDIA_DIR` at a persistent volume, or replace `MediaService` with object storage.

**Known limits.** Login throttling is in memory, so run one instance until it moves to a shared store.
Pictures uploaded but never saved with an item stay on disk until cleaned up. There is no two-factor sign-in yet.

## Orders, pricing and measurements

**Prices.** There is one making charge per garment (`garment_price`: making, and the cloth and lining a regular
size takes) and one price per canvas (`canvas_price`: fused, half canvas, full canvas), added for a jacket, suit or
three-piece suit. The rows are fixed, created by migration `V15`; staff only change figures
(`GET /api/v1/admin/catalogue/prices`, `PUT .../prices/garments/{garment}`, `PUT .../prices/canvases/{construction}`).
The old `making_price` table is no longer read.

**Larger and taller sizes.** `ClothAllowance` adds cloth from the customer's height, weight and measurements
(sent as `heightCm`, `weightKg` and the usual measurements). The bill's cloth line says so, the order's metres and
stock use the larger figure, and the order carries "Cloth to cut" with the reason for the workshop.
The browser repeats the same sum (`cloth-allowance.ts`); change both together.

**Bag and checkout.** A customer's bag is their newest order at step `PENDING_PAYMENT`; it can hold up to 20 garments.
`POST /api/v1/me/orders/bag/items` adds a garment (the bag is created on the first), `GET /api/v1/me/orders/bag` returns it
(204 when empty), `PUT` and `DELETE /api/v1/me/orders/{id}/items/{itemId}` change or remove one garment, and
`POST /api/v1/me/orders/{id}/place-cash` (delivery details, note, the total the customer saw) places the whole bag as one
order to be paid in cash on delivery. `PUT /api/v1/me/orders/{id}/contact` changes the delivery details until the tailor
confirms. The shop's delivery charge, sales tax rate and new-order email address are one row of `shop_settings`
(`GET`/`PUT /api/v1/admin/settings/checkout`, admins only). Tax is a percentage of the garments, not of delivery
(`OrderTotals`). A placed order keeps the rate and charge it was placed at. On placing, the customer is emailed a
confirmation and the shop a notice (`OrderEmailText`); in the local profile both are written to the log instead.

**Placing an order.** A signed-in customer posts their design to `POST /api/v1/me/orders`. The browser sends
stock by id only (cloth, lining, buttons, piping) plus the style choices, measurements and delivery details.
The server reads every name and price from the catalogue, works out the bill itself
(`GarmentPricing`: cloth per metre x cloth metres + lining per metre x lining metres + buttons + making + canvas)
and refuses the order with 409 if its total differs from the total the customer was shown. An item priced at 0
is "included". Everything is then copied into the order, so later catalogue changes never alter it.

| Call | What it does |
| --- | --- |
| `GET /api/v1/me/orders`, `GET /api/v1/me/orders/{id}` | The customer's own orders |
| `POST /api/v1/me/orders` | Save an order (status `PENDING_PAYMENT`) |
| `POST /api/v1/me/orders/{id}/checkout` | Open Stripe's payment page for it; returns the address |
| `POST /api/v1/me/orders/{id}/payment/refresh` | Ask Stripe whether it has been paid (used on return from payment) |
| `PUT /api/v1/me/orders/{id}`, `POST /api/v1/me/orders/{id}/cancel` | Change or cancel, only while unpaid |
| `GET /api/v1/admin/orders?status=&assigned=me|none&q=&page=&size=` | Staff order desk: filter, search, pages of 25 |
| `GET /api/v1/admin/orders/{id}` | One order with who has it, allowed next steps and its history |
| `PUT /api/v1/admin/orders/{id}/status` | Move an order on (optional note) |
| `POST /api/v1/admin/orders/{id}/notes`, `PUT /api/v1/admin/orders/{id}/assignee` | Add a workshop note; set who works on it |
| `GET /api/v1/admin/dashboard` | Figures for the staff home page |

Steps: `PENDING_PAYMENT` (saved, not paid) → `SUBMITTED` (paid) → `CONFIRMED` → `IN_PRODUCTION` → `READY` → `DELIVERED`, or `CANCELLED` before it is ready.

**Built for more garments.** An order holds items; each item is a garment with three plain lists: options
(key, name, value, label), measurements (code, name, centimetres) and bill lines. Nothing in the tables is
jacket-specific. To open another garment for online ordering: add its making prices and measurement guide in the
admin portal, build its designer in the app, and add it to `OrderService.ORDERABLE`.

**Measurement guide.** `measurement_definition` lists what customers are asked for per garment, with instructions,
an optional picture and a sensible range in centimetres. Staff manage it at Admin → Measurements; the seven jacket
measurements are seeded by `V4__measurements_and_orders.sql`. Customers may type inches or centimetres; values are
stored in centimetres and checked against the range on the server.

**Shirts.** A shirt is ordered through the same calls with `garment: SHIRT`. It differs from a jacket in five ways, all
decided in `OrderService.buildItem`: its cloth must be a shirting (`fabric.cloth_use`), its buttons shirt buttons, it has no
construction to choose (its one making price is the `SHIRT` / `STANDARD` row), no lining or piping, and it may be ordered
several alike (`quantity`, 1 to 20): every bill line and the total are multiplied (`GarmentPricing.times`) and the number is
stored as the `quantity` choice. A shirt monogram has at most 5 characters. Shirts cannot be ordered until staff add and
switch on the shirt making price (Admin → Making prices) and at least one shirting. The nine shirt measurements are seeded
by `V9__shirtings_and_shirt_orders.sql`.

**Not built yet.** Orders with more than one garment (the tables allow it; the API takes one), partial refunds,
and emails when an order moves from step to step (a confirmation is sent when it is paid).

## Staff roles

Every staff account has one role (`admin_user.role`):

| Role | May do |
| --- | --- |
| `ADMIN` | Everything: orders (including cancelling and giving orders to people), catalogue, prices, measurement guide, the team |
| `TAILOR` | The order desk and home page only: see orders, move them forward, write workshop notes, take an order nobody has |

- **Where it is enforced.** By URL in `SecurityConfig` (tailors reach `/api/v1/admin/orders/**`, `/dashboard` and
  `/auth/**` only), and per action in `OrderDeskPolicy` (who may cancel, who may assign). The app hides what a role
  cannot use, but the server refuses it regardless.
- **What a tailor is sent.** Only what is needed to make the garment: cloth, design, measurements, the customer's
  note, workshop notes and the order's steps. The API leaves out, for a tailor, the customer's name, email, phone and
  address, every price and total, and everything about payment (`OrderMapper.workshopView` / `workshopSummary`,
  decided by `OrderDeskPolicy.seesCustomer`, `seesMoney`, `seesEvent`). A tailor's search matches order numbers only,
  and designs that have not been placed (`PENDING_PAYMENT`) are not shown to tailors at all. This is done on the
  server: the data never reaches a tailor's browser.
- **Immediate effect.** `SessionAuthFilter` checks the account on every admin request, so switching an account off
  or changing its role applies on that person's next request, not at their next sign-in.
- **The team.** Admins manage accounts at `/api/v1/admin/staff` (add, change role, switch on or off, set a new
  password). Nobody can switch off or demote their own account, so there is always a working admin. Every staff
  member can change their own password at `PUT /api/v1/admin/auth/password`. Passwords need at least 12 characters.
- **History.** `order_event` records who did what to each order (placed, changed by the customer, moved, assigned,
  notes). Rows are only added, never changed.
- **To add a role** (for example a front desk): add it to `StaffRole`, to the `role` check in a new migration,
  to the URL rules in `SecurityConfig` and to `OrderDeskPolicy`.
- Existing accounts become `ADMIN` when `V5__staff_roles_and_order_desk.sql` runs.

## Payments (Stripe)

Customers pay in full at checkout on **Stripe's own hosted payment page**. Card numbers never reach this server
or its database, which keeps the shop in the simplest PCI category. Stripe works out sales tax from the delivery
address, shows delivery as free, accepts promotion codes, and offers whichever payment methods are switched on in
the Stripe account (cards, Apple Pay, Google Pay, Link, pay-later).

**How an order gets paid**
1. The customer's design is saved as an order with status `PENDING_PAYMENT`.
2. `POST /api/v1/me/orders/{id}/checkout` opens a Stripe Checkout Session for the order's subtotal and returns its
   address; the browser goes there. The customer enters delivery address, phone and payment details on Stripe.
3. Stripe calls `POST /api/v1/public/stripe/webhook`. The call must carry a valid Stripe signature
   (`StripeSignature`), and even then the server reads the session back from Stripe before believing it.
4. The order becomes `PAID` and `SUBMITTED`; tax, total, delivery address and phone are copied from Stripe; a
   confirmation email is sent; the tailor now sees it as work.
5. When the customer's browser returns, the order page asks the server to check with Stripe as well, so it is
   right even if the webhook is late (and local development works without webhooks).

An order can only be paid once: an open payment page is reused, and marking paid is safe to repeat.
Admins can refund a payment in full from the order page (`POST /api/v1/admin/orders/{id}/refund`); refunds made
in the Stripe dashboard are picked up through the webhook.

**Setting it up** (you do this; the keys are secrets and only ever live in the environment)
1. Create a Stripe account. Stay in **test mode** until everything works.
2. Put the secret key in `.env`: `STRIPE_SECRET_KEY=sk_test_...`
3. Sales tax: switch on **Stripe Tax** in the Stripe dashboard and add your tax registrations. Until you have,
   set `STRIPE_AUTOMATIC_TAX=false` or Stripe will refuse to open the payment page.
4. Webhook: in Stripe, add an endpoint `https://<your API host>/api/v1/public/stripe/webhook` for the events
   `checkout.session.completed`, `checkout.session.async_payment_succeeded`,
   `checkout.session.async_payment_failed` and `charge.refunded`, and put its signing secret in
   `STRIPE_WEBHOOK_SECRET=whsec_...`. Locally: `stripe listen --forward-to localhost:8080/api/v1/public/stripe/webhook`.
5. Set `APP_PUBLIC_URL` to the address customers use for the site (links back from payment start with it).
6. Pay for a test order with one of Stripe's test cards, then refund it from the admin order page.
7. Going live: swap in the live keys and a live webhook endpoint. Nothing else changes.

Without `STRIPE_SECRET_KEY` the shop still saves orders, and tells the customer online payment is not available yet.

Stripe replies are read at API version `2024-06-20` (`StripeClient.API_VERSION`), pinned so they keep their shape.

## Cash on delivery

While card payments are being set up (and afterwards, if you want to keep it), a customer can finish checkout
without a card: they give their name, phone and delivery address and pay in cash when the garment arrives.

- Switch: `CASH_PAYMENTS=true|false` in `.env` (`app.checkout.cash-enabled`, on by default). The storefront asks
  `GET /api/v1/public/checkout-options` and only shows the ways of paying that are really available, so with no
  Stripe key the customer simply sees cash.
- `POST /api/v1/me/orders/{id}/place-cash` moves the order from `PENDING_PAYMENT` to `SUBMITTED` with payment
  method `CASH`, still `UNPAID`. The tailor now sees it as work, and the customer gets the confirmation email.
- **The customer can still change or cancel the order from their account until a tailor confirms it**
  (`CustomerOrder.customerMayChange()`): the price is worked out again on the server each time, and every change
  is written to the order's history. Once it is `CONFIRMED`, or once money has been taken, only staff can change it.
- When the cash is handed over, an **admin** records it on the order page
  (`POST /api/v1/admin/orders/{id}/cash-received`). Tailors cannot record payments.
- No sales tax is worked out for cash orders. Ask your accountant what you must collect before going live with it.
- A customer's first order fills in the name and phone on their profile if those were empty.
