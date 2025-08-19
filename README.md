# CleverDev Import Service

A Spring Boot application for automated import of text notes from the Old System into the New System, preserving relationships between patients and users, and supporting updates of previously imported notes.

## Features

- **Automated Import**: Scheduled import every 2 hours at 15 minutes past the hour
- **Patient Mapping**: Maps clients from Old System to patients in New System using GUID
- **User Management**: Automatically creates users if they don't exist in the New System
- **Note Synchronization**: Imports new notes and updates existing ones based on modification dates
- **Active Patient Filtering**: Only imports notes for active patients (status_id ∈ {200, 210, 230})
- **Comprehensive Logging**: Detailed logging of import process, statistics, and errors
- **REST API**: Manual import triggers and status monitoring endpoints
- **Unit Tests**: Comprehensive test coverage for core functionality

## Architecture

### Database Schema

The application uses the following database tables:

- **company_user**: Stores user information with login as unique identifier
- **patient_profile**: Stores patient information with old_client_guid for mapping
- **patient_note**: Stores imported notes with old_note_guid for deduplication

### Key Components

- **ImportService**: Main service orchestrating the import process
- **OldSystemApiClient**: REST client for communicating with Old System API
- **Repositories**: JPA repositories for database operations
- **ImportController**: REST endpoints for manual operations

## Prerequisites

- Java 17 or higher
- Maven 3.6 or higher
- H2 Database (for development/testing)
- Access to Old System API (mock provided for testing)

## Quick Start

### 1. Clone and Build

```bash
git clone <repository-url>
cd cleverdev-import
mvn clean install
```

### 2. Configure Application

Edit `src/main/resources/application.yml` to configure:

- Database connection
- Old System API endpoint
- Scheduler settings
- Logging configuration

### 3. Run the Application

```bash
mvn spring-boot:run
```

The application will start on port 8080 with the following endpoints:

- **Health Check**: `GET /api/import/health`
- **Status**: `GET /api/import/status`
- **Manual Import**: `POST /api/import/trigger`
- **H2 Console**: `http://localhost:8080/h2-console`

## Configuration

### Application Properties

```yaml
# Database Configuration
spring:
  datasource:
    url: jdbc:h2:mem:testdb
    username: sa
    password: password

# Scheduler Configuration
scheduler:
  import:
    cron: "0 15 */2 * * *"  # Every 2 hours at 15 minutes past the hour
    enabled: true

# Old System API Configuration
old-system:
  api:
    base-url: http://localhost:8081
    timeout: 30000
    default-agency: default

# Logging Configuration
logging:
  level:
    com.cleverdev.importapp: DEBUG
  file:
    name: logs/import.log
```

### Environment Variables

You can override configuration using environment variables:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/cleverdev
export OLD_SYSTEM_API_BASE_URL=http://old-system-api.example.com
export SCHEDULER_IMPORT_ENABLED=true
```

## API Endpoints

### Health Check
```http
GET /api/import/health
```

Response:
```json
{
  "status": "UP",
  "service": "cleverdev-import",
  "timestamp": 1640995200000
}
```

### Import Status
```http
GET /api/import/status
```

Response:
```json
{
  "application": "CleverDev Import Service",
  "version": "1.0.0",
  "status": "running",
  "scheduler": "enabled",
  "cron": "0 15 */2 * * *"
}
```

### Manual Import Trigger
```http
POST /api/import/trigger
```

Response:
```json
{
  "success": true,
  "message": "Import completed successfully",
  "statistics": {
    "processedClients": 150,
    "totalClients": 200,
    "totalActivePatients": 180,
    "newNotes": 45,
    "updatedNotes": 12,
    "errors": 0
  }
}
```

## Old System API Integration

The application expects the Old System to provide the following REST endpoints. A WireMock-based mock implementation is provided for testing and development purposes.

### Mock API

A complete WireMock-based mock of the Old System API is available and can be run locally. See [OLD_SYSTEM_API_MOCK_README.md](OLD_SYSTEM_API_MOCK_README.md) for detailed information.

**Quick Start:**
```bash
# Run the standalone WireMock server
mvn exec:java -Dexec.mainClass="com.cleverdev.oldapi.WireMockServerRunner"

# Or run the Spring Boot application with WireMock
mvn spring-boot:run -Dspring-boot.run.main-class=com.cleverdev.oldapi.OldSystemApiMockApplication
```

The mock API will be available at `http://localhost:8081` and provides realistic responses for testing.

### API Endpoints

### Get All Clients
```http
POST /clients
Content-Type: application/json

{}
```

Response:
```json
[
  {
    "agency": "default",
    "guid": "client-guid-001",
    "firstName": "John",
    "lastName": "Doe"
  }
]
```

### Get Client Notes
```http
POST /notes
Content-Type: application/json

{
  "agency": "default",
  "dateFrom": "2024-01-01",
  "dateTo": "2024-01-31",
  "clientGuid": "client-guid-001"
}
```

Response:
```json
[
  {
    "comments": "Patient reported improvement",
    "guid": "note-guid-001",
    "modifiedDateTime": "2024-01-15T10:30:00",
    "loggedUser": "john.doe"
  }
]
```

## Import Process

The import process follows these steps:

1. **Fetch Clients**: Retrieve all clients from Old System API
2. **Get Active Patients**: Load active patients from New System database
3. **Match Clients to Patients**: Map clients to patients using old_client_guid
4. **Fetch Notes**: For each matching client, retrieve their notes from Old System
5. **Process Notes**: For each note:
   - Check if note already exists (using old_note_guid)
   - Create new note or update existing one
   - Create user if they don't exist
6. **Log Statistics**: Record import statistics and errors

## Testing

### Run Unit Tests
```bash
mvn test
```

### Run Integration Tests
```bash
mvn verify
```

### Test with Mock API
```bash
# Start the mock API
mvn exec:java -Dexec.mainClass="com.cleverdev.oldapi.WireMockServerRunner"

# In another terminal, run the main application
mvn spring-boot:run

# Test the import functionality
curl -X POST http://localhost:8080/api/import/trigger
```

### Test Coverage
The application includes comprehensive unit tests covering:
- Import service logic
- API client functionality
- Repository operations
- Error handling scenarios
- WireMock-based API mocking

## Monitoring and Logging

### Log Files
- Application logs: `logs/import.log`
- Console output with timestamps
- Structured logging for easy parsing

### Key Metrics
The application tracks:
- Number of processed clients
- Number of active patients
- New notes imported
- Updated notes
- Error count
- Import duration

### Log Levels
- **DEBUG**: Detailed import process information
- **INFO**: High-level import statistics
- **WARN**: Non-critical issues
- **ERROR**: Import failures and exceptions

## Deployment

### Docker Deployment

Create a Dockerfile:

```dockerfile
FROM openjdk:17-jre-slim
COPY target/cleverdev-import-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

Build and run:
```bash
docker build -t cleverdev-import .
docker run -p 8080:8080 cleverdev-import
```

### Production Configuration

For production deployment:

1. **Database**: Use PostgreSQL or MySQL instead of H2
2. **Logging**: Configure external logging service
3. **Monitoring**: Add health checks and metrics
4. **Security**: Configure authentication and authorization
5. **Scaling**: Consider horizontal scaling for high volume

## Troubleshooting

### Common Issues

1. **Old System API Unavailable**
   - Check network connectivity
   - Verify API endpoint configuration
   - Review API response format

2. **Database Connection Issues**
   - Verify database credentials
   - Check database server status
   - Review connection pool settings

3. **Import Failures**
   - Check application logs for detailed error messages
   - Verify data format compatibility
   - Review mapping logic

### Debug Mode

Enable debug logging:
```yaml
logging:
  level:
    com.cleverdev.importapp: DEBUG
    org.springframework.scheduling: DEBUG
```

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests for new functionality
5. Submit a pull request

## License

This project is licensed under the MIT License - see the LICENSE file for details.

