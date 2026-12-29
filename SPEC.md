# CateringBox specification

## Shared rules

- TODAY comes from CATERINGBOX_TODAY, unchanged at 2026-12-16.
- No hardcoded sample IDs or monetary results in application logic.
- Money is integer VND, with exact decimal computations and explicit rounding.
- PENDING, CONFIRMED and DELIVERED reserve portions per menu/day; CANCELLED does not.
- Remaining capacity = max(0, dailyLimit - reserved portions). Never mutate dailyLimit.

## Creation, filtering and confirmation

- Creation requires a future date, company name and at least five portions.
- Exceeding capacity returns 409; exact remaining capacity is accepted.
- Optional date and status filters combine predicates. Missing/empty filters are ignored.
- Nonempty dates must be valid YYYY-MM-DD calendar dates.
- Confirmation requires PENDING and deliveryDate >= TODAY.

## Quantity increases and history

- Require PENDING or CONFIRMED and deliveryDate > TODAY, subject to cutoff below.
- newQuantity is an integer greater than current quantity; add at most 30 portions per change.
- Allow at most two successful increases per order.
- Compare added portions with remaining capacity; exact equality succeeds.
- Each increase charges its first ten portions at unitPrice and later portions at 90%, rounded half up to integer VND.
- Preserve baseAmount; accumulate addedAmount.
- Atomically store order ID, old/new/added quantities, fee and configured date with the order update.
- Return order, current fee and persisted history.

## Kitchen cutoff decision

- **Question:** May orders scheduled tomorrow increase after the kitchen cutoff?
- **Decision:** No. Return 409 for deliveryDate = TODAY + 1.
- **Reason:** The kitchen has finalized tomorrow's quantities.
- **Test:** Increase tomorrow's CONFIRMED order; expect 409 with unchanged quantity/history.
- Creation and confirmation remain governed by their own rules.

## Delivery and report

- Delivery requires CONFIRMED and deliveryDate = TODAY.
- Optional lateMinutes defaults to zero and must be a nonnegative integer.
- Subtotal = baseAmount + addedAmount.
- Service fee = 5%, rounded upward to 1000 VND, capped at 150000 VND.
- Late minutes >= 30 waive the fee; 29 minutes still incur it.
- VAT = 8% of subtotal plus fee, nearest 1000 VND, half up.
- Persist all amounts, minutes, DELIVERED status and deliveredDate = TODAY.
- Report requires a nonempty valid date; select DELIVERED by deliveryDate.
- Return count, quantity, occupancy percentage and summed totalAmount.
- Occupancy uses total dailyLimit of all menus, rounds half up; zero capacity returns zero percent.

## API

| Method | Route | Input / output |
|---|---|---|
| GET | /api/orders | Optional date/status; orders |
| POST | /api/orders | Creation fields; order, HTTP 201 |
| POST | /api/orders/{id}/confirm | order |
| POST | /api/orders/{id}/quantity | newQuantity; order, fee, history |
| GET | /api/orders/{id} | order, history |
| POST | /api/orders/{id}/deliver | Optional lateMinutes; order |
| GET | /api/reports | Required date; daily metrics |

## Edge cases and errors

- Invalid/missing required data: 400; missing resources: 404; business conflicts: 409.
- Exact remaining capacity succeeds; exceeding by one fails without mutation.
- Today confirmation succeeds; today increase fails.
- Empty optional order date is ignored; empty report date returns 400.
- Fractional quantities/minutes and string values are rejected.
- Failed increases leave order and history unchanged.
- Existing seed modifyCount and addedAmount remain authoritative.

## Out of scope

- Cancellation, authentication, menu editing, reconstruction of historical changes absent from seed data.
- Changes to original SQL or sample-agent.diff.
- Hibernate ddl-auto=update recreates the history table after loading original init.sql.
