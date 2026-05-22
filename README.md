# Interview AI Platform

A Spring Boot backend with AI-powered interview question generation and answer evaluation.

## Features

- **Question Generation**: Generate technical interview questions based on role, difficulty, track, and tech stack
- **Answer Evaluation**: Evaluate candidate answers with AI-powered feedback, scoring, and suggested answers
- **PDF Reports**: Download evaluation reports as PDF
- **JWT Authentication**: Secure REST API endpoints
- **Rate Limiting**: Configurable rate limiting per IP

## Tech Stack

- **Backend**: Spring Boot 3.x, Java 21
- **Database**: MySQL (configurable)
- **AI**: Google Gemini API
- **Frontend**: HTML/CSS/JavaScript

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/interview/test` | Health check |
| POST | `/api/interview/generate` | Generate interview question |
| POST | `/api/interview/evaluate` | Evaluate answer |
| GET | `/api/interview/report/{id}` | Download PDF report |
| POST | `/api/auth/register` | Register user |
| POST | `/api/auth/login` | Login user |

## Setup

### Prerequisites
- Java 21+
- Maven 3.8+
- MySQL 8+

### Configuration

Set environment variables (or use `application-local.properties`):

```bash
DB_PASSWORD=your_mysql_password
JWT_SECRET=your_jwt_secret_key
GEMINI_API_KEY=your_gemini_api_key
```

### Run

```bash
./mvnw spring-boot:run
```

### Frontend

Open `frontend/index.html` in a browser.

## Project Structure

```
src/main/java/
├── controller/        REST endpoints
├── service/           Business logic
├── model/             Data models
├── repository/        Data access
├── security/          JWT auth
└── config/            Interceptors, exception handling
```

## License

MIT