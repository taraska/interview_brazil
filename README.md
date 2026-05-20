### Card Registry API (Spring Boot + PostgreSQL)

This API provides endpoints to authenticate, ingest card numbers (single JSON or a TXT file), and query existence securely. Card numbers are stored encrypted (AES-GCM) with a deterministic SHA-256 hash for lookups.

Key features
- JWT authentication (/auth/login).
- Insert single card (/cards) and bulk TXT upload (/cards/upload).
- Existence check with ID (/cards/exists?number=...).
- Request logging of method, path, status, duration, and user.
- OpenAPI docs via Swagger UI.

Requirements
- Java 21+
- Maven 3.9+
- PostgreSQL 13+

Configuration
Set environment variables (recommended) or edit src/main/resources/application.properties
- DB_URL: jdbc:postgresql://localhost:5432/cardsdb
- DB_USER: postgres
- DB_PASSWORD: password
- JWT_SECRET: a strong random secret for signing JWT tokens
- ENC_SECRET: a strong secret for AES-256 key derivation (required)
- ADMIN_USERNAME: default admin (default: admin)
- ADMIN_PASSWORD: default password (default: admin123)

Run locally
1. Create DB (if needed);
2. Run docker
   - docker run --name db-api -e POSTGRES_USER=root -e POSTGRES_PASSWORD=password -d postgres -p 5432:5432
   - docker exec -it db-api createdb -U root my-api
3. Build and run:
   - mvn spring-boot:run
   or
   - mvn -DskipTests package && java -jar target/testAPI-1.0.0.jar

OpenAPI/Swagger UI
- After starting the app: http://localhost:8080/swagger-ui/index.html

Authentication
- POST /auth/login with JSON body {"username":"admin","password":"admin123"}
- Response: {"access_token":"...","token_type":"Bearer","expires_in":3600}
- Use header Authorization: Bearer <token> for subsequent endpoints.

Endpoints
- POST /cards
  - Body: {"number": "4456897999999999"}
  - Response: {"id":"<uuid>"}

- POST /cards/upload (multipart/form-data)
  - Part name: file, content: TXT file as provided in repository format; any 13-19 digit sequences are captured.
  - Response: {"total_found":N, "inserted":M}

- GET /cards/exists?number=4456897999999999
  - Response: {"exists":true|false, "id":"<uuid>|null"}

Security and storage
- Card numbers are never stored in plaintext.
- We store:
  - number_enc: AES/GCM(ENC_SECRET, random IV) over the original number.
  - number_hash: SHA-256(number) for fast deterministic lookup and uniqueness.

Logging
- All requests are logged with method, uri, status, duration_ms, and user subject derived from JWT.

Notes
- Provide a strong ENC_SECRET; the service will fail to start if missing.
- Consider rotating JWT_SECRET/ENC_SECRET in production and using a KMS for secret management.
- For scalability, the index on number_hash enables fast existence checks; bulk upload de-duplicates within the batch and against DB.
