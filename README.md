
# 📚 Bookstore Management System

A backend REST API application developed using Java, Spring Boot,
Spring Security, JWT, Spring Data JPA, and MySQL.

The application provides secure book management, user authentication,
order processing, inventory management, and simulated payment processing.

## 🚀 Features

### Authentication and Authorization
- User registration and login
- JWT-based authentication
- BCrypt password encryption through one-way hashing
- Role-based access control (ADMIN and CUSTOMER)

### Book Management
- Add, update, and delete books
- Retrieve books by ID and ISBN
- Search books by title and author
- Filter books by category
- Pagination and sorting
- Duplicate ISBN prevention

### Order Management
- Place customer orders
- Retrieve customer order history
- Admin order management
- Order status updates
- Order cancellation
- Automatic stock deduction and restoration

### Payment Management
- Simulated payment processing
- Multiple payment methods
- Failed payment simulation and retry
- Duplicate payment prevention
- Simulated payment refunds
- Cash on delivery support

### Additional Features
- Global exception handling
- Request validation
- Database transaction management
- Pessimistic locking for inventory updates
- Swagger API documentation
- JUnit and Mockito testing

## 🛠️ Technology Stack

| Technology | Purpose |
|------------|---------|
| Java 17 | Programming language |
| Spring Boot 3.5.0 | Backend framework |
| Spring Web | REST API development |
| Spring Security | Authentication and authorization |
| JWT | Token-based authentication |
| Spring Data JPA | Database operations |
| Hibernate | ORM framework |
| MySQL | Relational database |
| Maven | Dependency management |
| Swagger / OpenAPI | API documentation |
| Postman | API testing |
| JUnit 5 | Automated testing |
| Mockito | Mock-based testing |
| H2 | In-memory test database |
| Git and GitHub | Version control |
| Spring Tools Suite 4 | Development environment |

## 🏗️ Application Architecture

The project follows a layered architecture:

Client (Postman / Swagger)
        |
        v
Controller Layer
        |
        v
Service Layer
        |
        v
Repository Layer
        |
        v
MySQL Database

Spring Security and JWT protect restricted endpoints.

## 📂 Project Structure

```text
BookstoreManagementSystem/
├── src/
│   ├── main/
│   │   ├── java/com/dhruven/bookstore/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   └── BookstoreManagementSystemApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/
│       └── resources/
│           └── application-test.properties
├── postman/
│   └── BookstoreManagementSystem.postman_collection.json
├── .gitignore
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

## 🗄️ Database Design

The application uses five database tables:

| Table | Description |
|-------|-------------|
| books | Book information and available stock |
| users | Customer and administrator accounts |
| orders | Customer order information |
| order_items | Individual items within an order |
| payments | Simulated payment transactions |

### Entity Relationships

- User to Order: One-to-Many
- Order to OrderItem: One-to-Many
- Book to OrderItem: One-to-Many
- Order to Payment: One-to-One

## 📡 REST API Endpoints

### Authentication APIs

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | /api/auth/register | Public |
| POST | /api/auth/login | Public |

### Book Management APIs

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | /api/books | ADMIN |
| GET | /api/books | Public |
| GET | /api/books/{id} | Public |
| GET | /api/books/isbn/{isbn} | Public |
| PUT | /api/books/{id} | ADMIN |
| DELETE | /api/books/{id} | ADMIN |
| GET | /api/books/search/title | Public |
| GET | /api/books/search/author | Public |
| GET | /api/books/category | Public |

### Order Management APIs

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | /api/orders | CUSTOMER |
| GET | /api/orders/my-orders | CUSTOMER |
| GET | /api/orders/{id} | ADMIN / Owner |
| GET | /api/orders | ADMIN |
| PATCH | /api/orders/{id}/status | ADMIN |
| PATCH | /api/orders/{id}/cancel | ADMIN / Owner |

### Payment Management APIs

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | /api/payments | CUSTOMER |
| GET | /api/payments/order/{orderId} | ADMIN / Owner |

**Total REST API Endpoints: 19**

## ⚙️ Installation and Setup

### Prerequisites

- Java Development Kit (JDK) 17
- MySQL Server
- Git
- Maven or the included Maven Wrapper
- Postman (optional)

### 1. Clone the repository

```bash
git clone https://github.com/dhruven357/BookstoreManagementSystem.git
cd BookstoreManagementSystem
```

### 2. Create the MySQL database

Execute the following commands using a MySQL administrator account.
Replace the example password with your own strong password.

```sql
CREATE DATABASE bookstore_db;

CREATE USER 'bookstore_user'@'localhost'
IDENTIFIED BY 'REPLACE_WITH_STRONG_PASSWORD';

GRANT ALL PRIVILEGES ON bookstore_db.*
TO 'bookstore_user'@'localhost';
```

Hibernate creates the required tables when the application starts.

### 3. Configure environment variables

Configure the following environment variables in your IDE
or local terminal before starting the application.

| Variable | Description |
|----------|-------------|
| SPRING_DATASOURCE_PASSWORD | MySQL user password |
| JWT_SECRET | Base64-encoded random secret of at least 32 bytes |

Alternatively, DB_PASSWORD can be used with the default
application.properties configuration.

Never commit real passwords, JWT secrets, or access tokens.

### 4. Run the application

Using Maven Wrapper on Windows:

```bash
mvnw.cmd spring-boot:run
```

Using PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Using Linux or macOS:

```bash
./mvnw spring-boot:run
```

The application runs at:

http://localhost:8080

### 5. Create an administrator

Register a dedicated administrator account using the
registration endpoint.

Public registration creates CUSTOMER accounts by default.

For local development, an authorized database administrator
can promote the dedicated account:

```sql
UPDATE users
SET role = 'ADMIN'
WHERE email = 'admin@example.com'
AND role = 'CUSTOMER';
```

Log in again to obtain a fresh JWT token.

## 📖 Swagger API Documentation

Swagger UI:

http://localhost:8080/swagger-ui/index.html

OpenAPI JSON:

http://localhost:8080/v3/api-docs

Use the Authorize button in Swagger UI to provide a JWT token
for protected endpoints.

## 🧪 Testing

The project includes 209 automated test cases covering:

| Test Class | Test Cases |
|------------|-----------:|
| BookServiceTest | 13 |
| UserServiceTest | 7 |
| AuthServiceTest | 7 |
| OrderServiceTest | 24 |
| PaymentServiceTest | 18 |
| BookControllerTest | 20 |
| UserControllerTest | 20 |
| OrderControllerTest | 30 |
| PaymentControllerTest | 24 |
| JwtServiceTest | 10 |
| SecurityConfigTest | 35 |
| Application Context Test | 1 |
| **Total** | **209** |

Run tests using:

```powershell
.\mvnw.cmd test
```

The automated tests use Mockito, MockMvc, Spring Security Test,
and an H2 in-memory database.

## 📮 Postman Collection

Import the following collection into Postman:

```text
postman/BookstoreManagementSystem.postman_collection.json
```

Configure local password and token variables before executing
protected API requests.

## 🔒 Security

- BCrypt password hashing
- JWT authentication
- Role-based authorization
- Stateless session management
- Externalized database credentials
- Request validation
- Ownership-based access control
- Duplicate email and ISBN prevention

## 📦 Order Lifecycle

```text
PENDING → CONFIRMED → SHIPPED → DELIVERED
    |          |
    └──────────┴──→ CANCELLED
```

Orders can be cancelled before shipping.

Inventory is deducted during order placement and restored
when an eligible order is cancelled.

## 💳 Supported Payment Methods

- UPI
- Credit Card
- Debit Card
- Net Banking
- Cash on Delivery

All payments and refunds are simulated for educational purposes.
No real payment gateway is integrated.

## 🔮 Future Enhancements

- Frontend integration
- Real payment gateway integration
- Shopping cart functionality
- Email notifications
- Docker containerization
- Cloud deployment
- Refresh token implementation
- Rate limiting
- Database migration management
- Upgrade to a supported Spring Boot release

## ⚠️ Project Scope

This project is developed for educational and internship purposes.
Production deployment requires additional security hardening,
dependency upgrades, and database integration testing.

## 👨‍💻 Developer

**Dhruven Bhatol**

Java Backend Developer

GitHub: https://github.com/dhruven357

## ⭐ Acknowledgements

Developed as a Java backend internship project to demonstrate
REST API development, Spring Boot, Spring Security, database
management, and automated software testing.
