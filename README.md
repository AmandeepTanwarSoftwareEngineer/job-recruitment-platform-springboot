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

Microservices behind an API gateway, with a React single-page frontend. Each service is its own Spring Boot app with its own database.

```mermaid
flowchart LR
    UI["⚛️ React + nginx<br/>:5173"] -->|"/api + Bearer token"| GW["🚪 API Gateway<br/>:8080<br/>checks JWT, routes"]
    GW -->|"/api/auth, /api/users"| AUTH["🔐 auth-service<br/>:8081"]
    GW -->|"/api/candidates"| CAND["👩‍💻 candidate-service<br/>:8082"]
    GW -->|"/api/companies, /api/jobs"| JOB["🏢 job-service<br/>:8083"]
    GW -->|"/api/applications"| APP["📄 application-service<br/>:8084"]
    APP -->|"REST: GET /internal/jobs/{id}"| JOB
    APP -->|"REST: GET /api/candidates/me"| CAND
    AUTH --> DB1[("auth_db")]
    CAND --> DB2[("candidate_db")]
    JOB --> DB3[("job_db")]
    JOB <-->|"first page of jobs"| RD[("🟥 Redis")]
    APP --> DB4[("application_db")]
    CAND -->|"candidate-profile-updated"| K[["📨 Kafka"]]
    K --> APP
    APP -->|"application-submitted"| K
    K --> NOTI["📧 notification-service"]
    NOTI -->|SMTP| M["Mailpit / Gmail"]
```

| Service | Owns | Port |
|---|---|---|
| **gateway** | Nothing. Checks the JWT and forwards `/api/**` to the right service | 8080 |
| **auth-service** | `users` (`auth_db`). Register, login, signs the JWT | 8081 |
| **candidate-service** | `candidates` (`candidate_db`). Job seeker profile | 8082 |
| **job-service** | `companies`, `jobs` (`job_db`), Redis cache | 8083 |
| **application-service** | `applications` (`application_db`) | 8084 |
| **notification-service** | Nothing. Kafka consumer that sends emails | none |
| **common** (library, not a service) | Error handling, JWT checking, current user, Kafka event classes | |

**How the services work together**

- **One database per service.** No service reads another service's tables. Links between services are plain ids (for example `applications.job_id`), not foreign keys.
- **JWT everywhere.** Only auth-service signs tokens. The token carries the user's id, name, email and role, so the other services know who is calling without asking auth-service. All services share `JWT_SECRET` and check the token themselves.
- **REST when an answer is needed now.** When someone applies, application-service calls job-service (does the job exist, who owns it) and candidate-service (the profile). It forwards the user's token on those calls. If a service is down, the user gets `503`.
- **Kafka when nobody has to wait.** `application-submitted` makes the recruiter's email go out. `candidate-profile-updated` keeps the candidate details that application-service stores on each application up to date.
- **Private endpoints.** `/internal/**` is for service-to-service calls only. The gateway forwards only `/api/**`, so the browser can't reach it.

### Authentication flow

```mermaid
sequenceDiagram
    participant U as React app
    participant G as Gateway
    participant A as auth-service
    participant J as job-service
    participant R as Redis
    U->>G: POST /api/auth/login
    G->>A: forward (public path)
    A->>A: Find user, verify BCrypt hash
    A-->>U: JWT (valid for 1 hour)
    U->>G: GET /api/jobs?page=0 (Bearer JWT)
    G->>G: Verify signature and expiry
    G->>J: forward
    J->>J: Verify the token again
    J->>R: Look up first page
    alt Cache hit
        R-->>J: Cached page
    else Cache miss
        J->>J: Read job_db, save page in Redis (10-minute TTL)
    end
    J-->>U: content, page, totalPages, totalElements
```

### Notification flow

```mermaid
sequenceDiagram
    participant U as Job seeker
    participant A as application-service
    participant C as candidate-service
    participant J as job-service
    participant K as Kafka
    participant N as notification-service
    U->>A: POST /api/applications (via gateway)
    A->>C: GET /api/candidates/me (user's token)
    A->>J: GET /internal/jobs/{id} (user's token)
    A->>A: Save application in application_db
    A->>K: Publish application-submitted (after commit)
    A-->>U: 201 Application saved
    K->>N: Event
    N->>N: Email the recruiter
```

---

## 🧰 Tech Stack

| Layer | Technology |
|---|---|
| **Backend** | Java 21, Spring Boot 4.2, Spring MVC, Spring Data JPA, Hibernate, Bean Validation, Lombok |
| **Microservices** | Spring Cloud Gateway (Server MVC), HTTP service clients (`@HttpExchange` + `RestClient`), database per service |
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

All endpoints go through the gateway on port 8080. All of them except register and login need the header `Authorization: Bearer <token>`.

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

Needs only Docker. It starts the gateway, the five services, the React frontend, MySQL, Redis, Kafka and Mailpit.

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
| API (gateway) | http://localhost:8080 |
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

Build everything once (this also installs the `common` library the services use):

```bash
./mvnw install -DskipTests      # Windows: .\mvnw.cmd install -DskipTests
```

Then start each service in its own terminal:

```bash
./mvnw -pl auth-service spring-boot:run
./mvnw -pl candidate-service spring-boot:run
./mvnw -pl job-service spring-boot:run
./mvnw -pl application-service spring-boot:run
./mvnw -pl notification-service spring-boot:run
./mvnw -pl gateway spring-boot:run
```

The gateway runs on `http://localhost:8080`. Each service creates its own database (`auth_db`, `candidate_db`, `job_db`, `application_db`) and tables automatically.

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

The tests need no database, Kafka or environment variables.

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

1. After the application is saved and committed, `ApplicationEventProducer` in application-service publishes an `ApplicationSubmittedEvent` to the Kafka topic `application-submitted`.
2. `NotificationConsumer` in notification-service (consumer group `notifications`) reads it and sends the email through Spring Mail.

If notification-service is down, applying still works. The events wait in Kafka and the emails go out when the service starts again.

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
├── pom.xml                 # Parent Maven project: lists every module
├── common/                 # Shared library: errors, JWT checking, current user, Kafka events
├── gateway/                # API Gateway (Spring Cloud Gateway): routes /api/** to the services
├── auth-service/           # Users, register, login, signs JWTs (+ the tests)
├── candidate-service/      # Job seeker profile, publishes profile changes to Kafka
├── job-service/            # Companies and jobs, Redis cache, /internal/jobs/{id}
├── application-service/    # Apply, track and review; calls job and candidate services
├── notification-service/   # Kafka consumer that sends emails
├── frontend/               # React application (nginx forwards /api to the gateway)
├── Dockerfile              # One Dockerfile for every service (build arg SERVICE)
└── docker-compose.yml      # Full stack: gateway, services, frontend, MySQL, Redis, Kafka, Mailpit
```

---

## 🗺 Roadmap

These are **planned** and not yet part of the code.

- [ ] Edit, delete and search jobs
- [ ] Database indexes tuned and verified with `EXPLAIN`
- [ ] CI pipeline with GitHub Actions
- [ ] Email the candidate when the application status changes
- [x] Split into microservices with an API Gateway and a database per service
- [ ] Service discovery (Eureka), circuit breakers (Resilience4j) and distributed tracing
- [ ] Cloud deployment on AWS

---

## 👤 Author

**Amandeep Singh**, Software Engineer
[GitHub](https://github.com/AmandeepTanwarSoftwareEngineer)

<div align="center">

⭐ **If you find this project useful, consider giving it a star.**

</div>
