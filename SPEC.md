# CateringBox specification
TODAY comes from CATERINGBOX_TODAY, unchanged at 2026-12-16. No hardcoded sample IDs or monetary results.
PENDING, CONFIRMED and DELIVERED reserve capacity per menu item and delivery date; CANCELLED does not. Capacity calculations never change dailyLimit. Creation requires a future date and at least 5 portions; insufficient capacity is 409.
Filtering date and status combines both predicates; dates must be real YYYY-MM-DD dates. Confirmation requires PENDING and deliveryDate >= TODAY.
Quantity increases require PENDING or CONFIRMED, deliveryDate > TODAY, at most two changes and 1..30 added portions. Charge the first ten added portions at unitPrice and the rest at 90%, rounded half up to integer VND. Keep baseAmount unchanged; accumulate addedAmount and store old/new/added quantities, fee and configured date atomically.
## Kitchen cutoff decision
Question: may tomorrow orders increase after kitchen cutoff? Decision: no, return 409 for deliveryDate = TODAY + 1. Reason: kitchen quantities have already been finalized. Test: increase a tomorrow CONFIRMED order returns 409 with unchanged quantity/history. Creation and confirmation are unaffected.
Delivery requires CONFIRMED and deliveryDate = TODAY. Optional lateMinutes defaults to zero and must be a nonnegative integer. Subtotal = baseAmount + addedAmount; service fee = 5%, ceiling to 1000 VND, capped at 150000; lateMinutes >= 30 waives the fee. VAT = 8% of subtotal plus fee, nearest 1000 half up. Persist all amounts and deliveredDate.
Report requires date; select DELIVERED by deliveryDate. Return order count, sum quantity, rounded half-up percentage of total capacity of all menu items, and sum totalAmount. Zero total capacity returns zero percent.
## API
GET /api/orders?date=&status=; POST /api/orders; POST /api/orders/{id}/confirm; POST /api/orders/{id}/quantity {newQuantity}; GET /api/orders/{id} includes history; POST /api/orders/{id}/deliver {lateMinutes}; GET /api/reports?date=.
Malformed/missing data: 400; missing resources: 404; invalid states, dates for actions or exhausted capacity: 409. No cancellation, authentication, menu editing or reconstruction of preexisting historical changes. Existing modifyCount and addedAmount remain authoritative for seed orders. Hibernate update recreates the history table after original init.sql.
