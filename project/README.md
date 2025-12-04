# COA Report Management System

Certificate of Analysis (COA) Report Management System for pharmaceutical companies. This system allows users to upload PDF reports, extract data using Apache PDFBox, store it in PostgreSQL, and modify specifications or test results with complete audit trail.

## System Architecture

### Backend
- **Java 21** with **Spring Boot 3.2.0**
- **PostgreSQL** database
- **Apache PDFBox 3.0.5** for PDF parsing
- **JWT** authentication
- **Spring Security** for role-based access control

### Frontend
- **React 18** with **TypeScript**
- **Material-UI (MUI)** for components
- **React Router** for navigation
- **Axios** for API calls

## Features

### 1. PDF Upload & Processing
- Upload Certificate of Analysis PDFs
- Automatic extraction of:
  - **Table 1 (Metadata)**: Product Name, Product Code, AR No, Batch No, Specification, Storage Condition, etc.
  - **Table 2 (Test Results)**: S.No, Test, Result, Specification, Objection
- Branch and Company association

### 2. Data Modification
- Update Specification
- Update Storage Condition
- Update Test Results
- Complete change history tracking

### 3. Role-Based Access Control
- **ADMIN**: Full system access
- **BRANCH_ADMIN**: Manage branch data
- **MANAGER**: Upload and modify reports
- **USER**: View reports only

### 4. Audit Trail
- All changes captured in `change_history` table
- Track old values, new values, user, and timestamp

## Prerequisites

- **Java 21**
- **Maven 3.6+**
- **PostgreSQL 12+**
- **Node.js 18+**
- **npm 9+**

## Database Setup

### 1. Create Database

```bash
psql -U postgres
CREATE DATABASE coa_report_db;
\q
```

### 2. Update Configuration

Edit `backend/src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/coa_report_db
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD
```

### 3. Initialize Database

The Spring Boot application will automatically create tables on first run using `spring.jpa.hibernate.ddl-auto=update`.

After the backend starts for the first time, run the initialization script:

```bash
psql -U postgres -d coa_report_db -f backend/src/main/resources/init-database.sql
```

This creates sample data:
- 1 Company: "Pharma MNC Corp"
- 3 Branches: New York, Boston, San Francisco
- 4 Users with different roles

## Backend Setup

### 1. Navigate to Backend Directory

```bash
cd backend
```

### 2. Build the Project

```bash
mvn clean install
```

### 3. Run the Application

```bash
mvn spring-boot:run
```

The backend will start on `http://localhost:8080`

## Frontend Setup

### 1. Navigate to Project Root

```bash
cd ..
```

### 2. Install Dependencies

```bash
npm install
```

### 3. Start Development Server

```bash
npm run dev
```

The frontend will start on `http://localhost:5173`

## Default Login Credentials

| Username     | Password     | Role          |
|--------------|--------------|---------------|
| admin        | password123  | ADMIN         |
| branchadmin  | password123  | BRANCH_ADMIN  |
| manager      | password123  | MANAGER       |
| user         | password123  | USER          |

## API Endpoints

### Authentication
- `POST /api/auth/login` - User login

### Companies & Branches
- `GET /api/companies` - Get all companies
- `GET /api/companies/{companyId}/branches` - Get branches by company

### Reports
- `POST /api/reports/upload` - Upload PDF (multipart/form-data)
- `GET /api/reports` - Get all reports (filtered by branch for non-admin)
- `GET /api/reports/{id}` - Get report by ID
- `GET /api/reports/product-names` - Get distinct product names
- `PUT /api/reports/update-field` - Update specification/test result
- `GET /api/reports/history/{entityType}/{entityId}` - Get change history

## Database Schema

### Tables

1. **companies** - MNC company information
2. **branches** - Branch locations
3. **users** - System users with roles
4. **reports** - COA report metadata (Table 1 from PDF)
5. **test_results** - Test results (Table 2 from PDF)
6. **change_history** - Audit trail for all modifications

### Key Relationships

- Company → Branches (1:N)
- Branch → Users (1:N)
- Branch → Reports (1:N)
- Report → Test Results (1:N)

## PDF Processing Logic

### Table 1 (Metadata) Extraction
The parser extracts key-value pairs from columns 1-2, 3-4, and 5-6:
- Product Name / Product Code / AR No
- Batch No / Batch Size / Mfg Date / Exp Date
- Specification / Storage Condition
- Sample Qty / Received Date
- Analysis Start/End Dates

**Note**: Table 1 appears on all pages but is extracted only once.

### Table 2 (Test Results) Extraction
The parser identifies the test results table by the header row containing "S.No", "Test", "Result", "Specification".
All subsequent rows are parsed as test results with columns:
- S.No
- Test
- Result
- Specification
- Objection (optional)

## Change History Tracking

Every update creates a record in `change_history`:
- Entity type (Report/TestResult)
- Entity ID
- Field name
- Old value
- New value
- Modified by (username)
- Modified at (timestamp)

## Building for Production

### Backend

```bash
cd backend
mvn clean package
java -jar target/coareport-1.0.0.jar
```

### Frontend

```bash
npm run build
```

Deploy the `dist/` folder to your web server.

## Troubleshooting

### Backend Issues

**Port 8080 already in use:**
```properties
server.port=8081
```

**Database connection failed:**
- Verify PostgreSQL is running
- Check credentials in `application.properties`
- Ensure database `coa_report_db` exists

### Frontend Issues

**API connection failed:**
- Verify backend is running on port 8080
- Check CORS configuration in SecurityConfig.java
- Update API_BASE_URL in `src/services/api.ts` if needed

### PDF Parsing Issues

**No data extracted:**
- Verify PDF is not encrypted
- Check PDF text extraction with `pdftotext` command
- Review table structure matches expected format
- Check console logs for parsing errors

## Technology Stack Summary

| Layer      | Technology                          |
|------------|-------------------------------------|
| Backend    | Java 21, Spring Boot 3.2.0         |
| Database   | PostgreSQL 12+                      |
| PDF Parser | Apache PDFBox 3.0.5                |
| Security   | Spring Security, JWT                |
| Frontend   | React 18, TypeScript                |
| UI Library | Material-UI (MUI)                   |
| HTTP Client| Axios                               |
| Build Tools| Maven (backend), Vite (frontend)    |

## License

Proprietary - Internal Use Only

## Support

For issues or questions, contact the development team.
