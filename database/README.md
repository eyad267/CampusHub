# Database Setup

This project uses MySQL 8 (`campushub_v2`).

## Which file to use
- `campushub_v2_full_reset.sql`: use this one locally. It drops and recreates `campushub_v2` with all tables, views, triggers, stored procedures, and demo data.
- `campushub_cloud_reset.sql`: same script without `CREATE DATABASE` or `USE`, for hosted MySQL databases.
- `campushub_cloud_no_triggers.sql`: cloud version without triggers (only if your host does not allow `CREATE TRIGGER`).

## How to load it locally

Using MySQL Workbench:
1. Open `campushub_v2_full_reset.sql`.
2. Run the whole script (`Ctrl+Shift+Enter`).

Using the terminal:
```bash
mysql -u root -p < database/campushub_v2_full_reset.sql
```
