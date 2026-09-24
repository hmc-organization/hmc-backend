# 🏥 HMC Backend (Health Medical Connect)

HMC Backend is the robust, secure, and scalable RESTful API powering the **Health Medical Connect** hospital management and patient triage system. Built with **Spring Boot 3** and **Java 21**, it handles authentication, Domain-Driven Design (DDD) structured user management, notifications, and core hospital business logic.

---

## 🚀 Tech Stack & Prerequisites

Before you begin, ensure you have the following installed on your machine:

* **Java Development Kit (JDK):** Version `21`
* **Build Tool:** Maven (`v3.8+`)
* **Database:** PostgreSQL (`v15+`)
* **Framework:** Spring Boot 3.x
* **Security:** Spring Security & JWT (JSON Web Tokens)
* **ORM:** Hibernate / Spring Data JPA
* **Database Migration:** Flyway

---

## 🛠️ Getting Started & Installation

To run this project locally, follow these steps:

### 1. Clone the repository

```bash
git clone https://github.com/{organization/username}/hmc-backend.git
cd hmc-backend

```

### 2. Database Setup

Ensure you have PostgreSQL running. Create a new database named `hmc_db`:

```sql
CREATE DATABASE hmc_db;

```

### 3. Configure Environment Variables (Security)

To keep our credentials secure, we use environment variables. You need to configure them in your local IDE (IntelliJ/Eclipse) or export them in your terminal before running the app.

The `src/main/resources/application.yaml` expects the following variables. **Never hardcode your credentials in the codebase!**

| Environment Variable | Description | Example / Default Value |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | The PostgreSQL database connection URL | `jdbc:postgresql://localhost:5432/hmc_db` |
| `SPRING_DATASOURCE_USERNAME` | PostgreSQL database user | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | PostgreSQL database password | `root123456` |
| `MAIL_USERNAME` | Your Gmail address used for sending emails | `example@gmail.com` |
| `MAIL_PASSWORD` | Your Google App Password (16 characters) | `abcd efgh ijkl mnop` |
| `GOOGLE_CLIENT_ID` | Google OAuth client ID for authentication | `GOOGLE_CLIENT_ID.apps.googleusercontent.com` |
| `CLOUDINARY_LOGO_URL` | Direct secure URL for the HMC email logo | `[https://res.cloudinary.com/.../hmc-logo.png](https://res.cloudinary.com/.../hmc-logo.png)` |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary account cloud name | `YOUR_CLOUDINARY_CLOUD_NAME` |
| `CLOUDINARY_API_KEY` | Cloudinary API Key | `YOUR_API_KEY_HERE` |
| `CLOUDINARY_API_SECRET` | Cloudinary API Secret | `YOUR_API_SECRET_HERE` |
| `SECURITY_MAX_FAILED_ATTEMPTS` | Max failed login attempts before account lockout | `5` |
| `SECURITY_LOCKOUT_DURATION_HOURS` | Duration of account lockout in hours | `1` |
| `SECURITY_RATE_LIMIT_REQUESTS` | Max requests allowed per IP via Bucket4j | `150` |
| `SECURITY_RATE_LIMIT_DURATION_HOURS` | Time window for IP rate limiting in hours | `1` |
| `JWT_SECRET` | Secret key used for signing and verifying JWT tokens | `YOUT_SECRET_KEY_HERE` |
| `JWT_EXPIRATION` | JWT token expiration time in milliseconds | `86400000` |
| `VONAGE_API_KEY` | Vonage API Key for sending SMS notifications | `YOUR_VONAGE_API_KEY` |
| `VONAGE_API_SECRET` | Vonage API Secret for sending SMS notifications | `YOUR_VONAGE_API_SECRET` |

**How to set them locally:**

* **If using IntelliJ IDEA / Eclipse:** Add them to your Run/Debug Configuration under "Environment variables" (e.g., `MAIL_USERNAME=myemail@gmail.com;JWT_SECRET=supersecret`).
* **If using Docker Compose:** Create a `.env` file in the same directory as your `docker-compose.yml` and add the variables there.

### 4. Build and Run the Application

Using Maven wrapper:

```bash
./mvnw clean install -DskipTests
./mvnw spring-boot:run

```

The server will start on `http://localhost:8080`.

---

## 🏛️ Project Architecture & Folder Structure

We follow a **Modular / Feature-Based Architecture** (Domain-Driven Design approach) to keep the codebase scalable and maintainable.

```text
src/main/java/ma/ensi/hmc/
├── core/                   # 🛡️ Global configurations and core functionalities
│   ├── config/             # Spring Security, WebSocket, and App configurations
│   ├── dto/                # 🆕 Global DTOs and API Responses (SuccessResponse, etc.)
│   ├── exception/          # Global Exception Handlers (Validation & Runtime errors)
│   └── security/           # JWT Services, Rate Limiting, Filters
│
├── modules/                # 🧩 Feature modules containing isolated business logic
│   ├── appointments/       # Patient appointments, slots, and stats
│   ├── auth/               # Authentication, 2FA & Password Reset
│   ├── departments/        # Hospital Departments configuration
│   ├── infrastructure/     # Rooms and Beds capacity management
│   ├── notifications/      # Notification preferences, SMS (Vonage), Email channels
│   ├── patients/           # Patient Management (Receptionist) & Self-Service Overview
│   ├── prescriptions/      # Medical prescriptions & PDF generation
│   └── users/              # System Users Management (Admins, Doctors, Base Entities)
│
└── resources/
    ├── db/migration/       # 🗄️ Flyway database migration scripts (V1__init_schema.sql)
    └── application.yaml    # Application configuration file

```

---

## 👥 Git Workflow & Conventional Commits

We follow a strict **GitHub Flow** with feature branches and pull requests. Each task or feature is developed in its own isolated branch and merged into the **`staging`** branch first.

### Step-by-Step Task Development Workflow:

1. **Create a feature branch from `staging`:**

```bash
git checkout staging
git pull origin staging
git checkout -b feature/your-feature-name

```

2. **Commit your changes logically (Atomic Commits) using Conventional Commits:**

```bash
git add .
git commit -m "refactor(patients): decouple patient management from users module"

```

3. **Push your branch to GitHub:**

```bash
git push -u origin feature/your-feature-name

```

4. **Open a Pull Request (PR):**

* Go to GitHub and open a Pull Request targeting the **`staging`** branch.
* Review changes, test integration with the frontend, and merge once approved.

### Commit Message Format

```text
<type>(<scope>): <short description>

```

### Allowed Types:

* `feat`: A new feature (e.g., `feat(auth): add JWT generation logic`)
* `fix`: A bug fix (e.g., `fix(core): resolve CORS issue on login endpoint`)
* `chore`: Maintenance, config changes, or dependencies (e.g., `chore(core): add twilio dependency`)
* `refactor`: Code change that neither fixes a bug nor adds a feature (e.g., `refactor(patients): migrate DDD structure`)
* `style`: Changes that do not affect the meaning of the code (formatting, white-space, etc.)

---

© 2026 Health Medical Connect - VisionX. All rights reserved.