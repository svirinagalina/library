# Структура проекта Library System

```
library-system/
│
├── gradle/                           # Gradle Wrapper
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
│
├── src/
│   ├── main/
│   │   ├── java/ru/adventacademy/library/
│   │   │   │
│   │   │   ├── controller/           # REST API контроллеры
│   │   │   │   ├── BookController.java
│   │   │   │   ├── ReaderController.java
│   │   │   │   └── LibraryController.java      # Операции через хранимые процедуры
│   │   │   │
│   │   │   ├── dto/                  # Data Transfer Objects
│   │   │   │   ├── BorrowBookRequest.java
│   │   │   │   ├── BorrowBookResponse.java
│   │   │   │   ├── ReturnBookResponse.java
│   │   │   │   ├── PopularBookDto.java
│   │   │   │   ├── DebtorDto.java
│   │   │   │   └── ReaderHistoryDto.java
│   │   │   │
│   │   │   ├── entity/               # JPA сущности (таблицы БД)
│   │   │   │   ├── Book.java
│   │   │   │   ├── Reader.java
│   │   │   │   └── BookLoan.java
│   │   │   │
│   │   │   ├── repository/           # Spring Data JPA репозитории
│   │   │   │   ├── BookRepository.java
│   │   │   │   ├── ReaderRepository.java
│   │   │   │   └── BookLoanRepository.java
│   │   │   │
│   │   │   ├── service/              # Бизнес-логика
│   │   │   │   ├── BookService.java
│   │   │   │   ├── ReaderService.java
│   │   │   │   └── StoredProcedureService.java  # ⭐ Вызов хранимых процедур
│   │   │   │
│   │   │   └── LibrarySystemApplication.java    # Главный класс
│   │   │
│   │   └── resources/
│   │       ├── application.properties      # Конфигурация приложения
│   │       ├── schema.sql                  # ⭐ Создание таблиц и хранимых процедур
│   │       └── data.sql                    # Тестовые данные
│   │
│   └── test/java/                    # Юнит-тесты (можно добавить)
│
├── build.gradle                      # Зависимости и конфигурация сборки
├── settings.gradle                   # Настройки Gradle проекта
├── gradlew                          # Gradle Wrapper скрипт (Unix)
├── gradlew.bat                      # Gradle Wrapper скрипт (Windows)
│
├── README.md                        # Полная документация
├── QUICKSTART.md                    # Быстрый старт
├── PROJECT_STRUCTURE.md             # Этот файл
├── api-examples.http                # Примеры HTTP запросов
└── .gitignore                       # Игнорируемые Git файлы
```

## Ключевые компоненты

### 🔑 StoredProcedureService.java
Центральный класс для работы с хранимыми процедурами PostgreSQL.
Использует `JdbcTemplate` для прямого вызова SQL функций.

**Методы:**
- `borrowBook()` - Вызывает `borrow_book()` процедуру
- `returnBook()` - Вызывает `return_book()` процедуру
- `updateOverdueStatus()` - Вызывает `update_overdue_status()` процедуру
- `getPopularBooks()` - Вызывает `get_popular_books()` процедуру
- `getDebtors()` - Вызывает `get_debtors()` процедуру
- `getReaderHistory()` - Вызывает `get_reader_history()` процедуру

### 🔑 schema.sql
Содержит определения всех таблиц и хранимых процедур PostgreSQL.

**Таблицы:**
- `readers` - Читатели библиотеки
- `books` - Книги
- `book_loans` - Выдачи книг

**Хранимые процедуры:**
1. `borrow_book(bookId, readerId, loanDays)` - Выдача книги
2. `return_book(loanId, finePerDay)` - Возврат книги с расчетом штрафа
3. `update_overdue_status()` - Обновление просроченных книг
4. `get_popular_books(limit)` - Топ популярных книг
5. `get_debtors()` - Список должников
6. `get_reader_history(readerId)` - История читателя

### 🔑 LibraryController.java
REST API endpoints для операций библиотеки через хранимые процедуры.

**Endpoints:**
```
POST   /api/library/borrow             - Выдать книгу
POST   /api/library/return/{loanId}    - Вернуть книгу
POST   /api/library/update-overdue     - Обновить просроченные
GET    /api/library/popular-books      - Популярные книги
GET    /api/library/debtors            - Должники
GET    /api/library/reader-history/{id} - История читателя
```

## Поток данных

### Пример: Выдача книги

```
HTTP Request → LibraryController.borrowBook()
                     ↓
               StoredProcedureService.borrowBook()
                     ↓
               JdbcTemplate.queryForObject()
                     ↓
          PostgreSQL: borrow_book() procedure
                     ↓
          - Проверяет читателя
          - Проверяет доступность книги
          - Создает запись в book_loans
          - Обновляет available_copies
                     ↓
               Возврат результата
                     ↓
          HTTP Response (JSON)
```

## Технологический стек

| Компонент | Технология | Назначение |
|-----------|------------|------------|
| Backend | Spring Boot 3.2.0 | Основной фреймворк |
| Database | PostgreSQL 14+ | СУБД |
| ORM | Spring Data JPA | Работа с БД (entities) |
| JDBC | JdbcTemplate | Вызов хранимых процедур |
| Build | Gradle | Сборка проекта |
| Validation | Jakarta Validation | Валидация входных данных |
| Logging | SLF4J + Logback | Логирование |

## Расширение проекта

### Добавление новой хранимой процедуры

1. **Создайте процедуру в `schema.sql`:**
```sql
CREATE OR REPLACE FUNCTION my_procedure(param1 INT)
RETURNS TABLE(result VARCHAR) AS $$
BEGIN
    -- ваша логика
END;
$$ LANGUAGE plpgsql;
```

2. **Добавьте метод в `StoredProcedureService.java`:**
```java
public List<MyDto> myProcedure(Integer param) {
    String sql = "SELECT * FROM my_procedure(?)";
    return jdbcTemplate.query(sql, this::mapToMyDto, param);
}
```

3. **Создайте endpoint в контроллере:**
```java
@GetMapping("/my-endpoint")
public ResponseEntity<List<MyDto>> myEndpoint(@RequestParam Integer param) {
    return ResponseEntity.ok(storedProcedureService.myProcedure(param));
}
```

### Добавление новой сущности

1. Создайте entity класс в `entity/`
2. Создайте repository в `repository/`
3. Создайте service в `service/`
4. Создайте controller в `controller/`
5. Добавьте таблицу в `schema.sql`

## Связанные файлы

- **README.md** - Полное описание проекта с примерами
- **QUICKSTART.md** - Пошаговая инструкция для быстрого старта
- **api-examples.http** - Готовые HTTP запросы для тестирования
