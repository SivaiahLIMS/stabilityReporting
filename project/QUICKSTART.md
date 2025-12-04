# Quick Start Guide - COA Report Management System

## Prerequisites Checklist
- [ ] Java 21 installed
- [ ] Maven installed
- [ ] PostgreSQL installed and running
- [ ] Node.js 18+ and npm installed

## Setup Steps

### 1. Database Setup (5 minutes)

```bash
# Login to PostgreSQL
psql -U postgres

# Create database
CREATE DATABASE coa_report_db;

# Exit
\q
```

### 2. Configure Backend (2 minutes)

Edit `backend/src/main/resources/application.properties`:

```properties
# Update these lines with your PostgreSQL credentials
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD
```

### 3. Start Backend (3 minutes)

```bash
# Open Terminal 1
cd backend
mvn clean install
mvn spring-boot:run
```

Wait until you see: `Started CoaReportApplication`

### 4. Initialize Database (1 minute)

```bash
# Open Terminal 2
psql -U postgres -d coa_report_db -f backend/src/main/resources/init-database.sql
```

### 5. Start Frontend (2 minutes)

```bash
# Terminal 2 (or new terminal)
npm install
npm run dev
```

### 6. Access Application

Open browser: `http://localhost:5173`

**Login credentials:**
- Username: `admin`
- Password: `password123`

## Test the System

### Test 1: Upload PDF
1. Login as `admin`
2. Click "Upload PDF"
3. Select Company: "Pharma MNC Corp"
4. Select Branch: "New York Branch"
5. Upload a COA PDF file
6. System will extract and display data

### Test 2: Modify Data
1. Click "Modify Data"
2. Select a Product Name
3. Choose Field Type (Specification/Storage Condition/Test Result)
4. Update the value
5. Click "Update Field"
6. Check change history is tracked

### Test 3: View Dashboard
1. Click "Dashboard"
2. View all uploaded reports
3. See test results count

## Default Users

| Username     | Password     | Role          | Capabilities                    |
|--------------|--------------|---------------|---------------------------------|
| admin        | password123  | ADMIN         | Full system access              |
| branchadmin  | password123  | BRANCH_ADMIN  | Manage branch data              |
| manager      | password123  | MANAGER       | Upload & modify reports         |
| user         | password123  | USER          | View reports only               |

## Troubleshooting

### Backend won't start
- Check PostgreSQL is running: `pg_isready`
- Verify database exists: `psql -U postgres -l | grep coa_report_db`
- Check Java version: `java -version` (should be 21)

### Frontend won't connect
- Verify backend is running on port 8080
- Check browser console for errors
- Clear browser cache and localStorage

### PDF parsing returns no data
- Ensure PDF is not password protected
- Check PDF has text (not scanned image)
- Review PDF structure matches expected format

## API Testing with cURL

### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password123"}'
```

### Get Companies
```bash
curl http://localhost:8080/api/companies \
  -H "Authorization: Bearer YOUR_TOKEN"
```

## Architecture Overview

```
┌─────────────────────────────────────────────────────────┐
│                    React Frontend                        │
│              (Material-UI, TypeScript)                   │
│                  Port: 5173                              │
└────────────────┬────────────────────────────────────────┘
                 │ HTTP/REST API
                 │ JWT Authentication
┌────────────────▼────────────────────────────────────────┐
│              Spring Boot Backend                         │
│          (Java 21, Spring Security)                      │
│                  Port: 8080                              │
└────────────────┬────────────────────────────────────────┘
                 │ JDBC
                 │
┌────────────────▼────────────────────────────────────────┐
│               PostgreSQL Database                        │
│         (Companies, Branches, Users,                     │
│      Reports, TestResults, ChangeHistory)                │
│                  Port: 5432                              │
└─────────────────────────────────────────────────────────┘
```

## Next Steps

1. Customize company and branch data
2. Add more users with different roles
3. Test PDF upload with your actual COA reports
4. Review change history tracking
5. Configure production database settings
6. Set up SSL/TLS for production

## Support

Refer to `README.md` for detailed documentation.
