## 📁 Бэкенд: `parking-backend`

```markdown
# 🅿️ Parking Backend - Автостоянка (серверная часть)

REST API для управления автостоянкой. Обеспечивает хранение данных о местах, клиентах, автомобилях и сессиях парковки.

## 📋 Требования

- Java 21
- Maven 3.8+
- Docker / Docker Compose (для PostgreSQL)
- PostgreSQL 16

## 🚀 Быстрый старт

### 1. Клонировать репозиторий

```bash
git clone https://github.com/test80git/parking-backend.git
cd parking-backend
```

### 2. Запустить PostgreSQL через Docker

```bash
docker-compose up -d
```

### 2.1. Удалить PostgreSQL через Docker

```bash
docker-compose down -v
```

### 3. Собрать и запустить приложение

```bash
./mvnw clean install
./mvnw spring-boot:run
```

Приложение будет доступно по адресу: `http://localhost:8080`

### Или через Docker Compose (полный запуск)

```bash
docker-compose -f docker-compose-full.yml up -d
```

## 🛠️ Технологии

| Технология | Версия | Назначение |
|------------|--------|------------|
| Java | 21 | Язык программирования |
| Spring Boot | 4.0.6 | Фреймворк |
| Spring JDBC | - | Работа с БД |
| PostgreSQL | 16 | База данных |
| Maven | 4.0.0 | Сборка проекта |
| Lombok | - | Генерация кода |

## 📁 Структура проекта

```
src/main/java/ru/parking/
├── config/              # Конфигурация (CORS)
├── controller/          # REST контроллеры
│   ├── ParkingController.java
│   ├── ClientController.java
│   ├── CarController.java
│   ├── OwnerController.java
│   └── ReportsController.java
├── service/             # Бизнес-логика
│   └── impl/            # Реализации сервисов
├── repository/          # Работа с БД (JdbcTemplate)
├── model/               # Сущности (DTO)
└── dto/                 # Объекты передачи данных

src/main/resources/
├── application.properties  # Конфигурация приложения
└── init.sql                # Инициализация БД
```

## 🗄️ API Endpoints

| Метод | URL | Описание |
|-------|-----|----------|
| **Стоянки** |||
| GET | `/api/v1/lots` | Список стоянок |
| GET | `/api/v1/lots/current` | Текущая стоянка |
| POST | `/api/v1/lots` | Создать стоянку |
| PUT | `/api/v1/lots/{id}` | Обновить стоянку |
| DELETE | `/api/v1/lots/{id}` | Удалить стоянку |
| PUT | `/api/v1/lots/{id}/set-current` | Сделать активной |
| **Места** |||
| GET | `/api/v1/lots/{lotId}/spots` | Список мест |
| **Сессии** |||
| GET | `/api/v1/lots/{lotId}/sessions` | Активные сессии |
| POST | `/api/v1/sessions` | Создать сессию |
| PUT | `/api/v1/sessions/{id}` | Обновить сессию |
| DELETE | `/api/v1/sessions/{id}` | Удалить сессию |
| PUT | `/api/v1/sessions/pay` | Оплатить |
| **Клиенты** |||
| GET | `/api/v1/clients` | Список клиентов |
| POST | `/api/v1/clients` | Создать клиента |
| PUT | `/api/v1/clients/{id}` | Обновить клиента |
| DELETE | `/api/v1/clients/{id}` | Удалить клиента |
| **Отчёты** |||
| POST | `/api/v1/reports/sessions` | Фильтрация сессий |

## 🐳 Docker

### Запуск только PostgreSQL

```bash
docker-compose up -d
```

### Полный запуск (PostgreSQL + Backend)

```yaml
# docker-compose-full.yml
version: '3.8'
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: parking_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./src/main/resources/init.sql:/docker-entrypoint-initdb.d/init.sql

  backend:
    build: .
    ports:
      - "8080:8080"
    depends_on:
      - postgres
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/parking_db
      SPRING_DATASOURCE_USERNAME: postgres
      SPRING_DATASOURCE_PASSWORD: postgres

volumes:
  postgres_data:
```

## ⚙️ Конфигурация

`application.properties`:

```properties
server.port=8080

spring.datasource.url=jdbc:postgresql://localhost:5433/parking_db
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.datasource.driver-class-name=org.postgresql.Driver

logging.level.ru.parking=DEBUG
```

## 🔗 Связанные репозитории

- [parking-frontend](https://github.com/test80git/parking-frontend) — клиентская часть

## 📝 Лицензия

MIT
