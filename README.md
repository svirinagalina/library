# Library Management System - Система управления библиотекой

Проект демонстрирует использование **хранимых процедур PostgreSQL** в Spring Boot приложении.

## Возможности

- Управление книгами и читателями (CRUD операции)
- **Выдача книг через хранимую процедуру** (проверка доступности, обновление статуса)
- **Возврат книг через хранимую процедуру** (автоматический расчет штрафов)
- **Статистика через хранимые процедуры**:
  - Популярные книги
  - Список должников
  - История читателя
  - Обновление статуса просроченных книг

## Технологии

- Java 17
- Spring Boot 3.2.0
- Spring Data JPA
- PostgreSQL 14+
- Lombok
- Gradle

## Установка и запуск

### 1. Настройка PostgreSQL

Создайте базу данных:

```sql
CREATE DATABASE library_db;
```

### 2. Настройка подключения

Отредактируйте `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/library_db
spring.datasource.username=ваш_пользователь
spring.datasource.password=ваш_пароль
```

### 3. Инициализация БД

Выполните SQL скрипты в следующем порядке:

```bash
# Создание таблиц и хранимых процедур
psql -U postgres -d library_db -f src/main/resources/schema.sql

# Загрузка тестовых данных
psql -U postgres -d library_db -f src/main/resources/data.sql
```

### 4. Запуск приложения

```bash
./gradlew bootRun
```

Приложение будет доступно по адресу: `http://localhost:8080`

## API Endpoints

### Книги

```http
GET    /api/books              # Получить все книги
GET    /api/books/{id}         # Получить книгу по ID
POST   /api/books              # Создать книгу
PUT    /api/books/{id}         # Обновить книгу
DELETE /api/books/{id}         # Удалить книгу
```

### Читатели

```http
GET    /api/readers            # Получить всех читателей
GET    /api/readers/{id}       # Получить читателя по ID
POST   /api/readers            # Создать читателя
PUT    /api/readers/{id}       # Обновить читателя
DELETE /api/readers/{id}       # Удалить читателя
```

### Операции с библиотекой (используют хранимые процедуры)

```http
POST   /api/library/borrow                    # Выдать книгу
POST   /api/library/return/{loanId}           # Вернуть книгу
POST   /api/library/update-overdue            # Обновить просроченные
GET    /api/library/popular-books?limit=10    # Популярные книги
GET    /api/library/debtors                   # Список должников
GET    /api/library/reader-history/{readerId} # История читателя
```

## Примеры использования

### 1. Создание читателя

```bash
curl -X POST http://localhost:8080/api/readers \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Петр",
    "lastName": "Сергеев",
    "email": "petr.sergeev@email.com",
    "phone": "+7-900-777-8899"
  }'
```

### 2. Выдача книги (вызов хранимой процедуры)

```bash
curl -X POST http://localhost:8080/api/library/borrow \
  -H "Content-Type: application/json" \
  -d '{
    "bookId": 1,
    "readerId": 1,
    "loanDays": 14
  }'
```

Ответ:
```json
{
  "loanId": 1,
  "message": "Книга успешно выдана",
  "dueDate": "2024-01-15T10:30:00",
  "success": true
}
```

### 3. Возврат книги (вызов хранимой процедуры с расчетом штрафа)

```bash
curl -X POST http://localhost:8080/api/library/return/1?finePerDay=10.00
```

Ответ при просрочке:
```json
{
  "success": true,
  "message": "Книга возвращена с просрочкой 3 дней",
  "fineAmount": 30.00
}
```

### 4. Получить популярные книги

```bash
curl http://localhost:8080/api/library/popular-books?limit=5
```

Ответ:
```json
[
  {
    "bookId": 1,
    "title": "Война и мир",
    "author": "Лев Толстой",
    "borrowCount": 15
  },
  ...
]
```

### 5. Получить должников

```bash
curl http://localhost:8080/api/library/debtors
```

Ответ:
```json
[
  {
    "readerId": 2,
    "firstName": "Мария",
    "lastName": "Петрова",
    "email": "maria.petrova@email.com",
    "overdueBooks": 2,
    "totalFine": 50.00
  },
  ...
]
```

### 6. История читателя

```bash
curl http://localhost:8080/api/library/reader-history/1
```

### 7. Обновить статус просроченных книг

```bash
curl -X POST http://localhost:8080/api/library/update-overdue
```

## Хранимые процедуры PostgreSQL

Проект включает следующие хранимые процедуры:

### 1. `borrow_book` - Выдача книги
- Проверяет активность читателя
- Проверяет наличие книги
- Предотвращает повторную выдачу одной книги
- Создает запись о выдаче
- Обновляет количество доступных экземпляров

### 2. `return_book` - Возврат книги
- Проверяет существование выдачи
- Рассчитывает штраф за просрочку
- Обновляет статус выдачи
- Увеличивает количество доступных экземпляров

### 3. `update_overdue_status` - Обновление просроченных
- Автоматически обновляет статус активных выдач с истекшим сроком

### 4. `get_popular_books` - Популярные книги
- Возвращает топ-N книг по количеству выдач

### 5. `get_debtors` - Список должников
- Возвращает читателей с просроченными книгами и суммой штрафов

### 6. `get_reader_history` - История читателя
- Возвращает полную историю выдач конкретного читателя

## Структура проекта

```
library-system/
├── src/main/java/ru/adventacademy/library/
│   ├── controller/          # REST контроллеры
│   ├── dto/                 # Data Transfer Objects
│   ├── entity/              # JPA сущности
│   ├── repository/          # Spring Data repositories
│   ├── service/             # Бизнес-логика
│   │   └── StoredProcedureService.java  # Вызов хранимых процедур
│   └── LibrarySystemApplication.java
├── src/main/resources/
│   ├── application.properties
│   ├── schema.sql           # Создание таблиц и процедур
│   └── data.sql             # Тестовые данные
└── build.gradle
```

## Особенности реализации

1. **JdbcTemplate для вызова процедур**: Использование `JdbcTemplate` позволяет напрямую вызывать хранимые процедуры PostgreSQL.

2. **Транзакционность**: Все операции с процедурами выполняются в транзакциях.

3. **Автоматический расчет штрафов**: Логика расчета штрафов находится в хранимой процедуре, а не в Java коде.

4. **Атомарность операций**: Выдача и возврат книг выполняются атомарно благодаря процедурам.

## Расширение функциональности

Вы можете легко добавить новые хранимые процедуры:

1. Создайте процедуру в `schema.sql`
2. Добавьте метод в `StoredProcedureService.java`
3. Создайте endpoint в соответствующем контроллере

## Лицензия

MIT
