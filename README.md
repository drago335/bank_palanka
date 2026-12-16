# 🏦 Bank Palanka — Core Banking & Payment Transaction Backend

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen?logo=springboot)
![Spring Security](https://img.shields.io/badge/Security-JWT%20%26%20RBAC-blue?logo=springsecurity)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791?logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)
![CI](https://github.com/drago335/bank_palanka/actions/workflows/maven.yml/badge.svg)

**Bank Palanka** is a multi-currency core banking RESTful API built with **Java 21** and **Spring Boot**. It implements customer onboarding, ISO 13616 (MOD 97) Bulgarian IBAN generation, atomic IBAN-to-IBAN money transfers with automatic currency conversion, deadlock prevention, failed-transaction audit logging, and stateless JWT security with Role-Based Access Control (`USER` & `ADMIN`).

---

## ✨ Key Features

- **Stateless Authentication & Authorization**: JWT Bearer token authentication (`jjwt`), BCrypt password hashing, and endpoint/method-level RBAC (`@PreAuthorize("hasRole('ADMIN')")`).
- **ISO 13616 IBAN Generation**: Automated generation and MOD 97 checksum validation of Bulgarian IBANs (`BG...`) supporting **BGN**, **EUR**, and **USD** accounts.
- **ACID Transfers & Deadlock Prevention**: Transactional IBAN-to-IBAN fund transfers with deterministic account lock ordering to prevent database deadlocks under concurrent load.
- **Multi-Currency Conversion**: Automatic exchange rate calculation when transferring funds between accounts denominated in different currencies.
- **Transaction Audit Trail**: Persists both `COMPLETED` and `FAILED` transfer attempts with detailed failure reasons (`errorMessage`) accessible to administrators.
- **Interactive API Documentation**: Full OpenAPI 3 / Swagger UI integration with Bearer token authorization support.
- **Automated CI Pipeline**: GitHub Actions workflow compiling the project and executing all **13 JUnit 5 & Mockito unit tests** on every push and pull request.

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 21 (Eclipse Temurin) |
| **Framework** | Spring Boot (Web, Data JPA, Security, Validation) |
| **Database** | PostgreSQL 16 + Hibernate ORM |
| **Authentication** | JSON Web Tokens (JWT) + BCrypt |
| **API Docs** | Springdoc OpenAPI / Swagger UI |
| **Testing** | JUnit 5, Mockito |
| **DevOps & CI** | Docker Compose, GitHub Actions (`maven.yml`) |

---

## 🏗️ Project Architecture

```text
src/main/java/org/example/
├── config/          # Spring Security, JWT filter chain, and OpenAPI/Swagger configuration
├── controller/      # REST API endpoints (Auth, Users, Accounts, Payments, Admin)
├── dto/
│   ├── request/     # Bean-validated incoming payloads (@Valid)
│   └── response/    # Decoupled API response models
├── exception/       # Custom domain exceptions & global exception handler
├── model/           # JPA entities (User, BankAccount, PaymentTransaction, Currency, Role)
├── repository/      # Spring Data JPA repositories & custom audit queries
├── service/         # Core business logic, ACID transfers, IBAN generator, audit service
└── util/            # IBAN MOD-97 & JWT helper utilities
