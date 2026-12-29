# Implementation plan

## 1. Baseline and specification

- Preserve baseline commit and original sample files.
- Document conventions, edge cases and cutoff policy before implementation.
- Verify secrets/generated directories are ignored.

## 2. Creation, filters and confirmation

- Implement capacity checks, combined filters and confirmation API/UI.
- Check exact/exceeded capacity, empty/invalid date, today confirmation and missing IDs.

## 3. Quantity increases

- Implement transactional increases, fee tiers and persistent history with React controls.
- Check 10/11 portions, two-change limit, cutoff and unchanged failed requests.
- Restart backend and read history to verify MySQL persistence.

## 4. Delivery and reporting

- Implement delivery amounts and daily report API/UI.
- Check ceiling/cap, 29/30 minutes, VAT half-up, wrong states/dates and seeded report.
- Check occupancy includes all menus, rounds half up and handles zero capacity.

## 5. Handover

- Run backend tests/package and frontend build.
- Exercise UI actions, F5 persistence and Console when browser access is available.
- Record actual evidence; leave blocked browser checks explicitly pending.
- Paste Git log, baseline diff stat and clean status directly into submission.md.
- Commit, verify clean status, update authorized remote and push.
