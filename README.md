# OpenAPI Postman Validator

Complete Java automation tool that validates OpenAPI 3.x specifications against MAIN and MOCK Postman collections, generating TWO separate detailed HTML reports.

## Features

✅ Validates OpenAPI 3.x YAML specifications  
✅ Compares spec with TWO separate Postman collections (MAIN & MOCK)  
✅ Generates TWO separate, detailed HTML reports  
✅ Validates paths, HTTP methods, headers, query parameters, request body  
✅ Clean, human-readable tabular reports  
✅ Interactive Swagger UI  
✅ ZERO placeholders - fully functional code  

## Technology Stack

- **Java 21**
- Spring Boot 3.2.3
- Maven
- Springdoc OpenAPI (Swagger UI)
- Jackson, SnakeYAML, Swagger Parser
- Thymeleaf, Lombok

## Prerequisites

1. **Java 21** - https://www.oracle.com/java/technologies/downloads/#java21
   ```bash
   java -version  # Should show 21.x.x
   ```

2. **Maven** - https://maven.apache.org/download.cgi
   ```bash
   mvn -version
   ```

## Quick Start

### 1. Build
```bash
cd openapi-postman-validator
mvn clean install
```

### 2. Run
```bash
mvn spring-boot:run
```

OR

```bash
java -jar target/openapi-postman-validator-1.0.0.jar
```

### 3. Access Swagger UI
```
http://localhost:8080/swagger-ui.html
```

## How to Use

### Step 1: Upload Files

**Endpoint:** `POST /api/v1/upload`

Upload three files via Swagger UI:
- **specFile**: OpenAPI YAML specification
- **mainCollection**: MAIN Postman collection JSON
- **mockCollection**: MOCK Postman collection JSON

**Response:**
```json
{
  "status": "success",
  "mainReportId": "uuid-1",
  "mockReportId": "uuid-2",
  "downloadLinks": {
    "mainReport": "/api/v1/report/main/uuid-1",
    "mockReport": "/api/v1/report/mock/uuid-2"
  }
}
```

### Step 2: Download Reports

**MAIN Report:** `GET /api/v1/report/main/{reportId}`  
**MOCK Report:** `GET /api/v1/report/mock/{reportId}`  

Or click download links directly in browser.

## Report Contents

Each HTML report includes:

### 1. Spec Validation Status
- ✅ Valid OpenAPI 3.x specification
- ❌ Invalid with error details

### 2. Per-API Comparisons

**Path Comparison**
- Validates path structure with variable placeholders

**HTTP Method Comparison**
- Ensures methods match (GET, POST, PUT, DELETE)

**Header Comparisons**
- Discrepancies section (errors & warnings)
- Matched headers section
- Validates types and formats
- Excludes: apikey, content-type, authorization, x-env

**Query Parameters**
- Validates presence and types
- Required vs optional parameters

**Request Body**
- Validates required fields
- Checks data types
- Nested field validation

### 3. Final Summary
- Total APIs checked
- APIs passed/warnings/failed
- Total errors & warnings

## Validation Rules

### ✅ Validated:
- OpenAPI 3.x spec validity
- Path structure (with variables)
- HTTP methods
- Header names and types
- Query parameter presence/types
- Request body structure/types

### ❌ NOT Validated:
- API responses
- Response body/schema
- HTTP status codes
- Excluded headers

## Project Structure

```
openapi-postman-validator/
├── src/main/java/com/
│   ├── OpenapiPostmanValidatorApplication.java
│   ├── controller/
│   │   └── ApiValidatorController.java
│   ├── service/
│   │   └── ValidationService.java
│   ├── model/
│   │   ├── ValidationReport.java
│   │   ├── ApiValidationResult.java
│   │   ├── ComparisonDetail.java
│   │   ├── ComparisonResult.java
│   │   └── PostmanCollection.java
│   ├── parser/
│   │   ├── OpenAPIParser.java
│   │   └── PostmanParser.java
│   ├── validator/
│   │   ├── APIValidator.java
│   │   ├── PathValidator.java
│   │   ├── HeaderValidator.java
│   │   └── BodyValidator.java
│   ├── report/
│   │   └── HtmlReportGenerator.java
│   └── config/
│       └── SwaggerConfig.java
├── src/main/resources/
│   ├── application.properties
│   └── templates/
│       └── validation-report.html
└── pom.xml
```

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/v1/upload | Upload spec and collections |
| GET | /api/v1/report/main/{id} | Download MAIN report |
| GET | /api/v1/report/mock/{id} | Download MOCK report |
| GET | /api/v1/health | Health check |
| GET | /swagger-ui.html | API documentation |

## Configuration

Edit `src/main/resources/application.properties`:

```properties
server.port=8080
spring.servlet.multipart.max-file-size=10MB
```

## Troubleshooting

**Port 8080 in use:**
- Change port in application.properties
- Or stop application using port 8080

**Build fails:**
- Verify Java 21: `java -version`
- Clear cache: `mvn clean`

**Files not uploaded:**
- Ensure valid YAML/JSON format
- Check file size < 10MB

## Company Standards

This project follows RAKBANK coding standards:
- Package structure: `com` root with subpackages
- Lombok for models (@Data, @Builder)
- Logger naming: `log` (not logger)
- Company group ID: `ae.rakbank`

## License

RAKBANK Internal Use

---
**Version:** 1.0.0  
**Java:** 21  
**Spring Boot:** 3.2.3
