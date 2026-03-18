# 📦 File Upload Service

A production-ready RESTful File Upload API built with **Spring Boot 3**, **H2 in-memory database**, and **Swagger / OpenAPI 3** documentation.

---

## 🛠 Tech Stack

| Technology | Version |
|---|---|
| Java | 17+ |
| Spring Boot | 3.2.5 |
| Spring Data JPA | (via Boot) |
| H2 Database | (in-memory) |
| SpringDoc OpenAPI | 2.5.0 |
| Lombok | latest |
| Maven | 3.8+ |

---

## 🚀 How to Build and Run

### Prerequisites
- **Java 17** or higher (`java -version`)
- **Maven 3.8+** (`mvn -version`)

### 1. Clone / unzip the project

```bash
unzip file-upload-service.zip
cd file-upload-service
```

### 2. Build the project

```bash
mvn clean package -DskipTests
```

### 3. Run the application

```bash
mvn spring-boot:run
```

Or run the packaged JAR directly:

```bash
java -jar target/file-upload-service-1.0.0.jar
```

The server starts on **`http://localhost:8080`**.

---

## 📄 API Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/files/upload` | Upload a file (multipart/form-data) |
| `GET` | `/files/{id}` | Download a file by its UUID |
| `GET` | `/files/{id}/metadata` | Get file metadata (no binary) |
| `GET` | `/files` | List all uploaded files |
| `DELETE` | `/files/{id}` | Delete a file by UUID |

---

## ✅ File Upload Rules

| Rule | Value |
|---|---|
| Allowed file types | `jpg`, `jpeg`, `png`, `pdf` |
| Maximum file size | **5 MB** |
| Storage location | `./uploads/` (relative to working directory) |
| Filename on disk | UUID-generated (e.g. `3fa85f64-5717-4562-b3fc-2c963f66afa6.pdf`) |

### HTTP Status Codes

| Scenario | Status |
|---|---|
| Successful upload | `201 Created` |
| Successful download / metadata | `200 OK` |
| Successful delete | `204 No Content` |
| Invalid file type | `415 Unsupported Media Type` |
| File size exceeded | `413 Payload Too Large` |
| File not found | `404 Not Found` |
| Server / I/O error | `500 Internal Server Error` |

---

## 🌐 Swagger UI

Once the app is running, open your browser:

```
http://localhost:8080/swagger-ui.html
```

You can also access the raw OpenAPI spec (JSON):

```
http://localhost:8080/api-docs
```

All endpoints are documented and testable directly from Swagger UI, including the file upload form.

---

## 🗄 H2 Console (Dev Only)

The H2 in-memory database console is available at:

```
http://localhost:8080/h2-console
```

| Field | Value |
|---|---|
| JDBC URL | `jdbc:h2:mem:filedb` |
| Username | `sa` |
| Password | *(leave blank)* |

> **Note:** Data resets on every application restart because H2 is in-memory.

---

## 🧪 Running Tests

```bash
mvn test
```

Tests include:

- **Unit tests** – `FileServiceTest.java` (Mockito, isolated from disk and DB)
- **Integration tests** – `FileControllerIntegrationTest.java` (full Spring context, MockMvc)
- **Utility tests** – `FileUtilTest.java` (parameterized, covers edge cases)

---

## 📋 Logging

All layers produce structured log output with context tags:

| Tag | Description |
|---|---|
| `[UPLOAD]` | File upload lifecycle |
| `[DOWNLOAD]` | File retrieval lifecycle |
| `[DELETE]` | File deletion lifecycle |
| `[METADATA]` | Metadata queries |
| `[VALIDATION]` | Type / size validation failures |
| `[VIRUS_SCAN]` | Mock virus scan activity |
| `[CONTROLLER]` | Incoming HTTP request tracking |
| `[STORAGE_ERROR]` | Disk I/O failures |

Log files are written to `logs/file-upload-service.log` in addition to the console.

---

## ⭐ Bonus Features Implemented

- ✅ **File download** with correct `Content-Type` and `Content-Disposition` headers
- ✅ **Delete endpoint** (`DELETE /files/{id}`) – removes from disk and H2
- ✅ **Unit tests** with Mockito (validation, metadata, list, delete)
- ✅ **Integration tests** with MockMvc (full round-trip including error cases)
- ✅ **Mock virus scan simulation** – logged per upload, ready to wire to a real AV provider

---

## 💡 Assumptions

1. **Authentication / authorisation** is out of scope; all endpoints are publicly accessible.
2. Files are stored under `./uploads/` relative to the current working directory. The directory is created automatically on first upload.
3. The H2 database is in-memory only; metadata is lost on restart. Switching to a persistent DB (PostgreSQL, MySQL) requires only a change to `application.properties`.
4. Content-type is taken from the multipart request header; the extension-based allow-list is the authoritative guard.
5. The virus scan is a **simulation** (50 ms sleep + log entry). To use a real scanner, replace the `runVirusScanSimulation` method in `FileService` with a call to ClamAV or a cloud AV API.
6. `spring.h2.console.enabled=true` is intentionally left on for evaluation convenience; this should be `false` in a production deployment.
