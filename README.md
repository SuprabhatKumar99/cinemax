# 🎬 CinemaX — Online Movie Ticket Booking System

CinemaX is a full-stack, microservices-based movie ticket booking platform that allows customers to discover movies, view shows by city and theater, select seats, make online payments, and manage their bookings.

The platform also provides an **Admin Console** for managing movies, theaters, shows, users/staff, and viewing platform analytics.

---

### Demo

**Live:** [click here](http://13.53.139.139/)

**Video:** [click here](https://youtu.be/cgTpd5Chl4g?si=AALVbHvCovr5U5un)

---

## Features

### 👤 Customer

* User registration and login
* JWT-based authentication
* Google OAuth2 login
* Browse currently showing movies
* Browse upcoming movies
* Movie details and information
* Search movies
* Select city and theater
* View available shows
* Interactive seat selection
* Temporary seat locking
* Online ticket booking
* Razorpay payment integration
* Booking confirmation
* My Bookings section
* Booking history
* Email notifications
* Responsive UI for desktop, tablet and mobile

### 🛠️ Admin

* Admin authentication and authorization
* Movie management
* Theater management
* Show management
* Staff management
* Booking management
* User management
* Platform analytics
* Revenue and booking statistics
* Dashboard metrics
* Role-based access control

### ⚡ Backend

* Microservices architecture
* API Gateway
* Service discovery using Eureka
* JWT authentication
* Redis caching
* Redis-based seat locking
* PostgreSQL persistence
* Flyway database migrations
* Elasticsearch movie search
* Apache Kafka event-driven communication
* Razorpay payment integration
* Email notifications
* SMS notification support
* Dockerized services
* Health and monitoring endpoints

---

## 🏗️ Architecture

```text
                         ┌──────────────────────┐
                         │   CinemaX Frontend    │
                         │   Angular 17 + SCSS   │
                         └──────────┬───────────┘
                                    │
                                    ▼
                         ┌──────────────────────┐
                         │      API Gateway      │
                         │       Port 8080       │
                         └──────────┬───────────┘
                                    │
             ┌──────────────────────┼──────────────────────┐
             │                      │                      │
             ▼                      ▼                      ▼
      ┌─────────────┐       ┌─────────────┐       ┌─────────────┐
      │ Auth Service│       │Movie Service│       │Booking      │
      │   :8081     │       │   :8082     │       │Service :8083│
      └──────┬──────┘       └──────┬──────┘       └──────┬──────┘
             │                     │                      │
             │                     │                      │
             ▼                     ▼                      ▼
          PostgreSQL           PostgreSQL              PostgreSQL
             │                     │                      │
             ▼                     ▼                      ▼
           Redis               Redis + ES               Redis
                                                           │
                                                           ▼
                                                        Kafka
                                                           │
                                                           ▼
                                             ┌─────────────────────┐
                                             │ Notification Service │
                                             │        :8084         │
                                             └─────────────────────┘

                         ┌─────────────────────┐
                         │    Admin Service    │
                         │       :8085         │
                         └─────────────────────┘

                         ┌─────────────────────┐
                         │  Eureka Registry    │
                         │       :8761         │
                         └─────────────────────┘
```

---

## 🧩 Microservices

| Service              |   Port | Responsibility                     |
| -------------------- | -----: | ---------------------------------- |
| API Gateway          | `8080` | API routing and CORS               |
| Auth Service         | `8081` | Authentication, users, JWT, OAuth2 |
| Movie Service        | `8082` | Movies, theaters, shows and search |
| Booking Service      | `8083` | Seats, bookings and payments       |
| Notification Service | `8084` | Email/SMS notifications            |
| Admin Service        | `8085` | Administration and analytics       |
| Eureka Server        | `8761` | Service discovery                  |

---

## 💻 Technology Stack

### Frontend

* Angular 17
* TypeScript
* Angular Material
* SCSS
* RxJS
* Nginx
* Docker

### Backend

* Java 21
* Spring Boot 4
* Spring Security
* Spring Cloud Gateway
* Spring Data JPA
* Spring Data Redis
* Spring Kafka
* Spring Cloud Netflix Eureka
* Spring Validation
* Flyway

### Databases & Infrastructure

* PostgreSQL
* Redis
* Elasticsearch
* Apache Kafka
* Docker

### External Services

* Razorpay — payments
* Google OAuth2 — social authentication
* SendGrid — email notifications
* Twilio — SMS notifications

---

# 📁 Project Structure

```text
cinemax/
│
├── api-gateway/
│
├── auth-service/
│
├── movie-service/
│
├── booking-service/
│
├── notification-service/
│
├── admin-service/
│
├── service-registry/
│
└── cinemax-frontend/
```

Each backend service is an independent Spring Boot application.

The frontend is an Angular application that communicates with the backend through the API Gateway.

---

# 🚀 Getting Started

## Prerequisites

Install the following before running CinemaX:

* Java 21
* Node.js 20+
* npm
* PostgreSQL
* Redis
* Elasticsearch
* Apache Kafka
* Maven
* Docker / Docker Compose
* Git

---

# 🔧 Backend Configuration

The backend services use environment variables for configuration.

Important variables include:

```env
DB_URL=jdbc:postgresql://localhost:5432/cinemax
DB_USERNAME=postgres
DB_PASSWORD=postgres

REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=

KAFKA_BROKERS=localhost:9092

ELASTICSEARCH_URI=http://localhost:9200

JWT_SECRET=your-secure-jwt-secret
JWT_ISSUER=cinemax

EUREKA_URL=http://eureka:eureka-secret@localhost:8761/eureka/
```

### Payment Configuration

For Razorpay:

```env
RAZORPAY_KEY_ID=your-key-id
RAZORPAY_KEY_SECRET=your-key-secret
RAZORPAY_WEBHOOK_SECRET=your-webhook-secret
```

### Email Configuration

```env
SENDGRID_API_KEY=your-sendgrid-api-key
SENDGRID_FROM_EMAIL=noreply@example.com
SENDGRID_FROM_NAME=CinemaX
```

### SMS Configuration

```env
TWILIO_ACCOUNT_SID=your-account-sid
TWILIO_AUTH_TOKEN=your-auth-token
TWILIO_FROM_NUMBER=your-phone-number
```

> **Never commit production credentials, JWT secrets, payment secrets, API keys or passwords to GitHub.**

---

# ▶️ Running the Backend

Clone the repository:

```bash
git clone https://github.com/<your-username>/cinemax.git
cd cinemax
```
```bash
cd parent folder

docker compose build
docker compose up
```
---

# 🌐 Running the Frontend

Navigate to the Angular application:

```bash
cd cinemax-frontend
```

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm start
```

The application will be available at:

```text
http://localhost:4200
```

The frontend communicates with the backend through:

```text
http://localhost:8080
```

---

# 🐳 Docker

Each backend microservice contains its own Dockerfile.

The frontend also contains a multi-stage Docker build using:

```text
Node.js → Angular Build → Nginx
```

Build a backend service:

```bash
docker build -t cinemax-movie-service ./movie-service
```

Run it:

```bash
docker run -p 8082:8082 cinemax-movie-service
```

Build the frontend:

```bash
docker build -t cinemax-frontend ./cinemax-frontend
```

Run the frontend:

```bash
docker run -p 4200:80 cinemax-frontend
```

---

# 🔐 Authentication

CinemaX uses JWT-based authentication.

Authentication flow:

```text
User
  │
  ▼
Login / Register
  │
  ▼
Auth Service
  │
  ▼
JWT Access Token
  │
  ▼
Angular Auth Interceptor
  │
  ▼
API Gateway
  │
  ▼
Protected Microservice
```

Access tokens are short-lived, while refresh tokens are used to maintain the user's authenticated session.

Google OAuth2 is also supported.

---

# 🎟️ Booking Flow

```text
Browse Movies
      │
      ▼
Select Movie
      │
      ▼
Select City
      │
      ▼
Select Theater
      │
      ▼
Select Show
      │
      ▼
Select Seats
      │
      ▼
Seats Locked in Redis
      │
      ▼
Payment
      │
      ▼
Razorpay
      │
      ▼
Payment Verification
      │
      ▼
Booking Confirmation
      │
      ▼
Kafka Event
      │
      ▼
Notification Service
      │
      ├── Email
      │
      └── SMS
```

---

# 🔒 Seat Locking

CinemaX uses Redis for temporary seat locking.

When a customer selects seats:

```text
Available Seat
      │
      ▼
Redis Lock
      │
      ▼
5 Minute Reservation
      │
      ├── Payment Successful
      │       ↓
      │    Booking Confirmed
      │
      └── Timeout / Failure
              ↓
          Seat Released
```

This prevents multiple customers from booking the same seats simultaneously.

The default seat lock duration is:

```text
5 minutes
```

The maximum number of seats allowed per booking is:

```text
10 seats
```

---

# 💳 Payment Processing

CinemaX integrates with Razorpay for online payments.

Payment flow:

```text
Create Booking
      │
      ▼
Create Razorpay Order
      │
      ▼
Customer Completes Payment
      │
      ▼
Payment Verification
      │
      ▼
Booking Confirmation
```

Payment-related endpoints are routed through the API Gateway.

---

# 📨 Event-Driven Notifications

CinemaX uses Apache Kafka for asynchronous communication.

Important events include:

```text
booking.confirmed
booking.cancelled
payment.failed
seat.released
```

For example:

```text
Booking Service
      │
      │ booking.confirmed
      ▼
     Kafka
      │
      ▼
Notification Service
      │
      ├── Email
      │
      └── SMS
```

This keeps notification processing independent from the main booking transaction.

---

# 🔎 Movie Search

Movie discovery is supported by Elasticsearch.

```text
Angular
   │
   ▼
API Gateway
   │
   ▼
Movie Service
   │
   ▼
Elasticsearch
   │
   ▼
Search Results
```

Redis caching is also used for frequently accessed movie data.

---

# 📊 Admin Analytics

The Admin Service provides analytics for the CinemaX platform, including areas such as:

* Total bookings
* Revenue
* Movie performance
* Theater performance
* Booking trends
* User/customer activity
* Operational statistics

Frequently requested analytics can be cached using Redis to reduce database load.

---

# 🔌 API Gateway Routes

The API Gateway exposes the following main route groups:

```text
/api/v1/auth/**
/api/v1/movies/**
/api/v1/search/**
/api/v1/shows/**
/api/v1/theaters/**
/api/v1/bookings/**
/api/v1/payments/**
/api/v1/webhooks/**
/api/v1/admin/**
```

Clients should normally communicate with the Gateway rather than directly calling individual microservices.

---

# 📚 API Documentation

The Movie Service and Admin Service expose Springdoc/OpenAPI documentation.

When running locally, Swagger UI is available through the respective services:

```text
Movie Service:
http://localhost:8082/swagger-ui.html

Admin Service:
http://localhost:8085/swagger-ui.html
```

---

# 🖥️ Frontend Routes

The Angular application includes pages for:

```text
/
 /auth/login
 /auth/register
 /movies
 /movies/coming-soon
 /movies/:id
 /booking/seats/:showId
 /booking/payment
 /booking/confirmation
 /bookings
```

Protected booking and account routes require authentication.

---

# 🛡️ Security

CinemaX implements multiple security mechanisms:

* JWT authentication
* Spring Security
* Role-based authorization
* Admin-only endpoints
* OAuth2 authentication
* Password hashing
* CORS configuration
* Short-lived access tokens
* Refresh tokens
* Environment-based secrets
* Non-root Docker containers

Production secrets should always be provided through environment variables or a secure secret-management system.

---

# 📱 Responsive Design

The CinemaX frontend is designed to work across:

* 📱 Mobile
* 📲 Tablet
* 💻 Desktop
* 🖥️ Large screens

The UI uses Angular Material together with custom SCSS styling.

---

# 🧪 Testing (Do not Test have it have error)
 
Run backend tests with: 

```bash
./mvnw test
```

Run frontend tests with:

```bash
npm test
```

Build the Angular application:

```bash
npm run build:prod
```

---

# 📈 Production Considerations

For production deployment, consider:

* HTTPS/TLS
* Managed PostgreSQL
* Redis cluster
* Kafka cluster
* Elasticsearch cluster
* Kubernetes
* Load balancing
* Centralized logging
* Metrics and monitoring
* Secret management
* Database backups
* CDN for media assets
* Object storage such as S3
* Rate limiting
* Distributed tracing

---

# 🗺️ Future Improvements

Potential future enhancements:

* [ ] Movie reviews and ratings
* [ ] Personalized movie recommendations
* [ ] Multiple payment providers
* [ ] Coupon and promotional code system
* [ ] Loyalty/reward points
* [ ] Push notifications
* [ ] Advanced admin analytics
* [ ] Multi-language support
* [ ] Advanced Elasticsearch recommendations
* [ ] Kubernetes deployment
* [ ] CI/CD pipeline
* [ ] Centralized observability with Prometheus and Grafana

---

# 🤝 Contributing

Contributions are welcome.

1. Fork the repository
2. Create a feature branch

```bash
git checkout -b feature/my-feature
```

3. Make your changes
4. Commit your changes

```bash
git commit -m "feat: add my feature"
```

5. Push the branch

```bash
git push origin feature/my-feature
```

6. Open a Pull Request

---

# 📄 License

This project is currently intended for educational and portfolio purposes.

Add the appropriate license before using CinemaX commercially.

---

# 👨‍💻 Author

**CinemaX**

A full-stack movie ticket booking platform built using modern Angular, Spring Boot, microservices and cloud-native technologies.

---

## ⭐ If you like CinemaX

Give the repository a ⭐ on GitHub and feel free to explore, fork, and improve the project.

```text
CinemaX
Movie Discovery • Show Selection • Seat Booking • Payments • Notifications
```


## Designed and Developed By Suprabhat Kumar