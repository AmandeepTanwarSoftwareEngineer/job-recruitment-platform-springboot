<div align="center">

# 💼 Job & Recruitment Platform

**A full-stack hiring platform where recruiters post jobs and job seekers apply and track their applications.**

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-JWT-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?style=for-the-badge&logo=react&logoColor=black)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-8-FF4438?style=for-the-badge&logo=redis&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache_Kafka-3.9-231F20?style=for-the-badge&logo=apachekafka&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)

[Features](#-features) •
[Architecture](#-architecture) •
[API](#-api-reference) •
[Getting Started](#-getting-started) •
[Notifications](#-notifications) •
[Roadmap](#-roadmap)

</div>

---

## ✨ Features

| 🧑‍💼 Recruiter | 👩‍💻 Job Seeker |
|---|---|
| Create a company profile | Create and update a candidate profile |
| Post jobs (full-time, part-time, internship, contract) | Browse all jobs, newest first |
| View own jobs and all jobs, with pagination | Apply with an optional cover letter |
| See applications received for own jobs | Track the status of every application |
| Update application status and add a private note | One application per job, duplicates are blocked |
| Get an email when someone applies | |

### Engineering highlights

- 🔐 **Stateless JWT authentication** using Spring Security's OAuth2 Resource Server (HS256)
- 🛡️ **Role-based access control** with `@PreAuthorize` for `RECRUITER` and `JOB_SEEKER`
- 🏢 **Data ownership checks**: a recruiter can review only applications to their own company's jobs
- 🔑 **BCrypt password hashing**, with the same login error for a wrong email or password
- 📄 **Server-side pagination** with a fixed page size and a stable response shape
- 🚀 **Redis caching** of the first page of jobs, cleared when a new job is posted, with a 10-minute TTL
- 📨 **Event-driven notifications**: a new application is published to Kafka after the database commit, and a consumer emails the recruiter
- 🐳 **One-command deployment** of the whole stack with Docker Compose
- ⚡ **No N+1 queries** on job and application lists, using `@EntityGraph`
- 🚫 **Duplicate protection** with a unique database constraint and a `409 Conflict` response
- 🧯 **Global exception handling** with one consistent JSON error format
- ✅ **Tests** with JUnit 5, Mockito and MockMvc

---

## 🏗 Architecture

A layered Spring Boot application with a React single-page frontend.

```mermaid
flowchart LR
    UI["⚛️ React + Vite<br/>:5173"] -->|"REST /api + Bearer token"| SEC["🔐 Spring Security<br/>JWT validation"]
    subgraph API["☕ Spring Boot :8080"]
        SEC --> C["Controllers"]
        C --> S["Services"]
        S --> R["Repositories<br/>Spring Data JPA"]
    end
    R --> DB[("🐬 MySQL")]
    S <-->|"First page of jobs"| RD[("🟥 Redis<br/>:6379")]
    S -->|"application-submitted"| K[["📨 Kafka<br/>:9092"]]
    K --> N["Notification consumer"]
    N -->|SMTP| M["📧 Mailpit / Gmail<br/>:1025"]
```

### Authentication flow

```mermaid
sequenceDiagram
    participant U as React app
    participant A as Spring Boot API
    participant R as Redis
    participant D as MySQL
    U->>A: POST /api/auth/login
    A->>D: Find user by email
    A->>A: Verify BCrypt hash
    A-->>U: JWT (valid for 1 hour)
    U->>A: GET /api/jobs?page=0 (Bearer JWT)
    A->>A: Verify signature and expiry
    A->>R: Look up first page
    alt Cache hit
        R-->>A: Cached page
    else Cache miss
        A->>D: Fetch first page of jobs
        A->>R: Save with 10-minute TTL
    end
    A-->>U: content, page, totalPages, totalElements
```

### Notification flow

```mermaid
sequenceDiagram
    participant U as Job seeker
    participant A as Spring Boot API
    participant D as MySQL
    participant K as Kafka
    participant M as Mail server
    U->>A: POST /api/applications
    A->>D: Save application
    D-->>A: Commit
    A->>K: Publish application-submitted (after commit)
    A-->>U: Application saved
    K->>A: Consumer receives the event
    A->>M: Email the recruiter
```

---

## 🧰 Tech Stack

| Layer | Technology |
|---|---|
| **Backend** | Java 21, Spring Boot, Spring MVC, Spring Data JPA, Hibernate, Bean Validation, Lombok |
| **Security** | Spring Security, OAuth2 Resource Server, JWT, BCrypt |
| **Database** | MySQL |
| **Caching** | Redis, Spring Cache |
| **Messaging** | Apache Kafka, Spring for Apache Kafka |
| **Email** | Spring Mail, Mailpit (local test inbox) |
| **Containers** | Docker, Docker Compose, nginx (serves the frontend) |
| **Frontend** | React 19, Vite |
| **Testing** | JUnit 5, Mockito, MockMvc |
| **Build** | Maven, npm |

---

## 📡 API Reference

All endpoints except register and login need the header `Authorization: Bearer <token>`.

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Create an account |
| `POST` | `/api/auth/login` | Public | Log in and receive a token |
| `POST` | `/api/companies` | Recruiter | Create your company |
| `GET` | `/api/companies/me` | Recruiter | View your company |
| `POST` | `/api/jobs` | Recruiter | Post a job |
| `GET` | `/api/jobs?page=0` | Signed in | All jobs, 5 per page |
| `GET` | `/api/jobs/mine?page=0` | Recruiter | Your company's jobs |
| `GET` | `/api/candidates/me` | Job Seeker | View your profile |
| `PUT` | `/api/candidates/me` | Job Seeker | Create or update your profile |
| `POST` | `/api/applications` | Job Seeker | Apply to a job |
| `GET` | `/api/applications/mine` | Job Seeker | Your applications |
| `GET` | `/api/applications/received` | Recruiter | Applications to your jobs |
| `PATCH` | `/api/applications/{id}/status` | Recruiter | Update status and note |

**Application statuses:** `APPLIED` · `REVIEWED` · `SHORTLISTED` · `REJECTED` · `HIRED`

<details>
<summary><b>📦 Example: paginated jobs response</b></summary>

```json
{
  "content": [
    {
      "id": 18,
      "title": "Java Backend Developer",
      "description": "Build REST APIs with Spring Boot.",
      "location": "Noida",
      "salary": "6-8 LPA",
      "jobType": "FULL_TIME",
      "companyId": 3,
      "companyName": "Example Tech",
      "createdAt": "2026-11-16T10:20:30"
    }
  ],
  "page": 0,
  "totalPages": 4,
  "totalElements": 18
}
```

</details>

<details>
<summary><b>⚠️ Example: validation error response</b></summary>

```json
{
  "timestamp": "2026-11-16T10:15:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "fieldErrors": {
    "email": "Email must be valid"
  }
}
```

</details>

---

## 🚀 Getting Started

### Clone the repository

```bash
git clone https://github.com/AmandeepTanwarSoftwareEngineer/job-recruitment-platform-springboot.git
cd job-recruitment-platform-springboot
```

### Option A: Docker Compose (easiest)

Needs only Docker. It starts the app, the React frontend, MySQL, Redis, Kafka and Mailpit.

Create a `.env` file next to `docker-compose.yml`:

```env
DB_PASSWORD=your-db-password
JWT_SECRET=replace-with-a-random-string-of-32-plus-characters
```

```bash
docker compose up --build
```

| What | URL |
|---|---|
| App (frontend) | http://localhost:5173 |
| API | http://localhost:8080 |
| Mailpit inbox (notification emails) | http://localhost:8025 |

Stop with `docker compose down`. Add `-v` to also delete the MySQL data.

### Option B: Run each part yourself

#### Prerequisites

- Java 21
- MySQL running on port `3307` (change `spring.datasource.url` if yours uses another port)
- Docker, to run Redis, Kafka and Mailpit
- Node.js 18, 20 or 22+

#### 1. Set environment variables

| Variable | Description |
|---|---|
| `DB_PASSWORD` | Password of the MySQL `root` user |
| `JWT_SECRET` | Random string of at least 32 characters, used to sign tokens |

```bash
# macOS / Linux
export DB_PASSWORD="your-db-password"
export JWT_SECRET="replace-with-a-random-string-of-32-plus-characters"
```

```powershell
# Windows PowerShell
$env:DB_PASSWORD="your-db-password"
$env:JWT_SECRET="replace-with-a-random-string-of-32-plus-characters"
```

#### 2. Start Redis, Kafka and Mailpit

```bash
docker run -d --name jobportal-redis -p 6379:6379 redis:8
docker run -d --name jobportal-kafka -p 9092:9092 apache/kafka:3.9.0
docker run -d --name jobportal-mailpit -p 1025:1025 -p 8025:8025 axllent/mailpit
```

The containers do not start by themselves after a reboot. Start them again with:

```bash
docker start jobportal-redis jobportal-kafka jobportal-mailpit
```

#### 3. Start the backend

```bash
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

The API runs on `http://localhost:8080`. The database `job_portal` and its tables are created automatically.

#### 4. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173**. Vite forwards `/api` requests to the backend.

### Run tests

```bash
./mvnw test                     # Windows: .\mvnw.cmd test
```

MySQL must be running and the environment variables set.

---

## ⚡ Caching

Only the first page of all jobs (`GET /api/jobs?page=0`, the newest 5) is cached in Redis. Other pages and `/api/jobs/mine` always read from MySQL.

| Event | What happens |
|---|---|
| First request | Read from MySQL, then saved in Redis |
| Later requests | Served from Redis |
| New job posted | Cache is cleared |
| After 10 minutes | Cache entry expires |

Changes made directly in MySQL can take up to 10 minutes to appear. Redis must be running, because the first page of jobs and job posting depend on it.

To see cache hits and misses in the backend console, add this to `application.properties`:

```properties
logging.level.org.springframework.cache=TRACE
```

To inspect or clear the cached entry (with Docker Compose, use `docker compose exec redis redis-cli` instead):

```bash
docker exec -it jobportal-redis redis-cli
KEYS *
TTL firstJobs::0
DEL firstJobs::0
```

---

## 📨 Notifications

When a job seeker applies, the recruiter who owns the job gets an email.

1. After the application is saved and committed, `ApplicationEventProducer` publishes an `ApplicationSubmittedEvent` to the Kafka topic `application-submitted`.
2. `NotificationConsumer` (consumer group `notifications`) reads it and sends the email through Spring Mail.

If Kafka is down, applying still works. The send fails after 3 seconds and the error is logged, so that email is not sent. A message that is not valid JSON is logged and skipped.

**Mail server.** The default is Mailpit, a local test inbox that catches every email. Open **http://localhost:8025** to read them. No password is needed.

To send real email through Gmail, set these environment variables:

| Variable | Value |
|---|---|
| `MAIL_HOST` | `smtp.gmail.com` |
| `MAIL_PORT` | `587` |
| `MAIL_AUTH` | `true` |
| `MAIL_STARTTLS` | `true` |
| `MAIL_USERNAME` | Your Gmail address |
| `MAIL_PASSWORD` | A Google App Password |

Only new applications send an email. Status updates do not notify the candidate yet.

---

## 📂 Project Structure

```text
├── src/main/java/com/achal/jobportal
│   ├── auth/           # Register and login
│   ├── company/        # Recruiter company profile
│   ├── job/            # Job posting and listing
│   ├── candidate/      # Job seeker profile
│   ├── application/    # Apply, track and review applications
│   ├── notification/   # Kafka producer, consumer and email
│   ├── security/       # JWT and Spring Security configuration
│   ├── config/         # Cache configuration
│   ├── exception/      # Global error handling
│   └── ...             # Shared user entity and DTOs
├── src/test/java       # Unit and web layer tests
├── frontend/src        # React application
├── frontend/Dockerfile # Builds the React app and serves it with nginx
├── Dockerfile          # Builds the Spring Boot jar and runs it
└── docker-compose.yml  # Full stack: app, frontend, MySQL, Redis, Kafka, Mailpit
```

---

## 🗺 Roadmap

These are **planned** and not yet part of the code.

- [ ] Edit, delete and search jobs
- [ ] Database indexes tuned and verified with `EXPLAIN`
- [ ] CI pipeline with GitHub Actions
- [ ] Email the candidate when the application status changes
- [ ] Split into microservices with API Gateway, service discovery and circuit breakers
- [ ] Cloud deployment on AWS

---

## 👤 Author

**Amandeep Singh**, Software Engineer
[GitHub](https://github.com/AmandeepTanwarSoftwareEngineer)

<div align="center">

⭐ **If you find this project useful, consider giving it a star.**

</div>
