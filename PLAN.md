# Implementation plan
1. Preserve baseline; document rules and cutoff before implementation.
2. Implement capacity, combined filters and confirmation. Check exact/exceeded capacity, malformed dates, today confirmation and missing IDs.
3. Implement transactional increases and persistent history. Check 10/11 portions, two-change limit, rollback, cutoff and capacity equality.
4. Implement delivery and report. Check fee ceiling/cap, 29/30 minutes, VAT half-up, wrong states/dates and seeded report.
5. Connect every action in React, reload history, build frontend and run backend tests. Record actual evidence and review diff/status.
