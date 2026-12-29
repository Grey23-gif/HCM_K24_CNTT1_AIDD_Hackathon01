# Project rules

## Stack and scope

- Java 17, Spring Boot 3, MySQL 8, React/Vite.
- Use meaningful English names for new files, classes, variables, tables and columns.
- Keep changes within CateringBox, tests and delivery documentation.
- Preserve sample-agent.diff, database/init.sql and configured TODAY.
- Never commit .env, build output, .gradle, node_modules or dist.

## Implementation rules

- Return JSON errors as {"error":"..."}: 400 invalid input, 404 missing resources, 409 business conflicts.
- Use exact integer/decimal money calculations and explicit rounding.
- Persist order changes and history in the same transaction.
- Serialize capacity-changing requests to prevent overbooking.
- Never mutate dailyLimit when calculating capacity.

## Verification

- Backend: ./gradlew.bat test bootJar from cateringbox-order/backend with JDK 17.
- Start backend: ./gradlew.bat bootRun from the same directory.
- Frontend: npm install, npm run dev, npm run build from cateringbox-order/frontend.
- Verify successful and boundary cases, recording actual inputs/results in submission.md.
- Distinguish MySQL, H2 and browser evidence. Never claim unperformed browser checks.
