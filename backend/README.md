# Backend

Spring Boot (Java 21) + Thymeleaf + MySQL 8.

## Setup and run
1. Load `../database/campushub_v2_full_reset.sql` into MySQL.
2. Copy `src/main/resources/application-local.properties.example` to `src/main/resources/application-local.properties` and put your MySQL username and password.
3. Run:
   ```bash
   ./mvnw spring-boot:run
   ```
4. Open `http://localhost:8080`.

To run tests:
```bash
./mvnw test
```

## Main folders in `src/main`
- `java/.../config/` - login security, role redirect, timezone, and background jobs
- `java/.../controller/` - page routes for public pages, students, and admin
- `java/.../service/` - business logic and MySQL stored procedure calls
- `java/.../model/` and `repository/` - database tables and queries
- `java/.../validator/` and `dto/` - form classes and validation
- `resources/templates/` - Thymeleaf HTML pages
- `resources/static/` - CSS and JS files

See `PAGE_CONTRACT.md` for all URLs and form fields.
