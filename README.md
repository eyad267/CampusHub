# CampusHub

University events and ticket booking website built with Spring Boot, Thymeleaf, and MySQL.

## What you need
- Java 21
- MySQL 8

## How to run it

1. Open MySQL and run `database/campushub_v2_full_reset.sql` (check `database/README.md`).
2. Copy `backend/src/main/resources/application-local.properties.example` to `backend/src/main/resources/application-local.properties` and put your MySQL username and password in it.
3. Start the app:
   - Windows: double click `run.bat`
   - Linux / Mac: run `./run.sh`
4. Open `http://localhost:8080` in your browser.

To run tests:
```bash
cd backend && ./mvnw test
```

## Demo accounts

Admin:
- `mohamed.kilany@campushub.edu` / `Mm12345678`
- `eyadadmin@gmail.com` / `1234567890`

Student:
- `sara.ahmed@campushub.edu` / `Campus@123`
- `omar.khaled@campushub.edu` / `Campus@123`

## Folders and files
- `backend/` - Java Spring Boot code, HTML templates, CSS, and JS
- `database/` - SQL scripts for tables, triggers, procedures, and sample data
- `Dockerfile` - container setup for cloud hosting
- `run.bat` / `run.sh` - scripts to start the app locally
