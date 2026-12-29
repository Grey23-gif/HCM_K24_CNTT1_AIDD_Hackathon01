# Project rules
Use meaningful English identifiers. Keep changes within CateringBox and delivery documentation. Never modify sample-agent.diff or commit .env, build directories or dependencies.
Java 17 Spring Boot backend, MySQL 8, React/Vite frontend. Return JSON errors with 400 for invalid input, 404 for missing resources and 409 for business conflicts. Preserve configured TODAY. Use exact integer/decimal money calculations, transactions for mutations and persistent history.
Run backend: backend/gradlew.bat bootRun from backend. Frontend: npm install, npm run dev, npm run build. Verify boundary cases and record actual outputs in submission.md.
