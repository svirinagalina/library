# Особенности реализации Library System

## 🎯 Основные возможности

### 1. Хранимые процедуры PostgreSQL

Проект демонстрирует 6 хранимых процедур с различной функциональностью:

#### 📚 `borrow_book()` - Выдача книги
**Особенности:**
- Проверка активности читателя
- Проверка наличия книги в библиотеке
- Предотвращение повторной выдачи одной книги одному читателю
- Атомарное уменьшение количества доступных экземпляров
- Автоматический расчет даты возврата
- Использование `FOR UPDATE` для предотвращения race conditions

**SQL:** `SELECT * FROM borrow_book(bookId, readerId, loanDays)`

#### 📖 `return_book()` - Возврат книги
**Особенности:**
- Автоматический расчет штрафа за просрочку
- Расчет количества дней просрочки с использованием `EXTRACT(DAY FROM ...)`
- Обновление статуса выдачи
- Атомарное увеличение количества доступных экземпляров
- Возвращает информацию о штрафе

**SQL:** `SELECT * FROM return_book(loanId, finePerDay)`

#### ⚠️ `update_overdue_status()` - Массовое обновление
**Особенности:**
- Пакетное обновление статусов просроченных книг
- Возвращает количество обновленных записей
- Может вызываться по расписанию (например, через scheduler)

**SQL:** `SELECT * FROM update_overdue_status()`

#### 📊 `get_popular_books()` - Статистика популярности
**Особенности:**
- Аналитический запрос с группировкой и сортировкой
- Подсчет количества выдач для каждой книги
- Параметр для ограничения результатов
- Использование агрегатной функции `COUNT()`

**SQL:** `SELECT * FROM get_popular_books(limit)`

#### 💰 `get_debtors()` - Анализ должников
**Особенности:**
- Комплексный запрос с JOIN таблиц
- Фильтрация по статусу и дате просрочки
- Суммирование штрафов с использованием `COALESCE()`
- Сортировка по размеру задолженности

**SQL:** `SELECT * FROM get_debtors()`

#### 📜 `get_reader_history()` - История читателя
**Особенности:**
- Полная история операций читателя
- JOIN двух таблиц (book_loans + books)
- Сортировка по дате
- Возвращает структурированные данные

**SQL:** `SELECT * FROM get_reader_history(readerId)`

---

## 🔧 Технические решения

### 1. JdbcTemplate для вызова процедур

Вместо использования `@Procedure` аннотации JPA, используется прямой вызов через `JdbcTemplate`:

```java
String sql = "SELECT * FROM borrow_book(?, ?, ?)";
return jdbcTemplate.queryForObject(sql, this::mapToBorrowBookResponse,
    request.getBookId(),
    request.getReaderId(),
    request.getLoanDays());
```

**Преимущества:**
- Полный контроль над SQL запросом
- Явное указание параметров
- Простота отладки
- Гибкость в обработке результатов

### 2. Маппинг результатов процедур

Создание DTO объектов из `ResultSet`:

```java
private BorrowBookResponse mapToBorrowBookResponse(ResultSet rs, int rowNum)
    throws SQLException {
    Integer loanId = (Integer) rs.getObject("loan_id");
    String message = rs.getString("message");
    Timestamp dueDate = rs.getTimestamp("due_date");

    // Маппинг в DTO
}
```

### 3. Транзакционность

Все операции с хранимыми процедурами обернуты в транзакции:

```java
@Transactional
public BorrowBookResponse borrowBook(BorrowBookRequest request) {
    // вызов процедуры
}
```

### 4. Разделение на слои

```
Controller → Service → StoredProcedureService → JdbcTemplate → PostgreSQL
```

Каждый слой имеет свою ответственность:
- **Controller**: HTTP endpoints, валидация входных данных
- **Service**: Бизнес-логика (для обычных CRUD)
- **StoredProcedureService**: Вызов хранимых процедур
- **Repository**: Простые операции с БД через JPA

---

## 📋 Проверки в хранимых процедурах

### 1. Проверка существования записей

```sql
SELECT is_active INTO v_reader_active FROM readers WHERE id = p_reader_id;
IF NOT FOUND THEN
    RETURN QUERY SELECT NULL::INT, 'Читатель не найден'::VARCHAR, NULL::TIMESTAMP;
    RETURN;
END IF;
```

### 2. Бизнес-правила

```sql
-- Проверка, нет ли у читателя этой же книги на руках
IF EXISTS (
    SELECT 1 FROM book_loans
    WHERE book_id = p_book_id
    AND reader_id = p_reader_id
    AND status = 'ACTIVE'
) THEN
    RETURN QUERY SELECT NULL::INT, 'У читателя уже есть эта книга'::VARCHAR, NULL::TIMESTAMP;
    RETURN;
END IF;
```

### 3. Блокировка записей

```sql
SELECT available_copies INTO v_available_copies
FROM books
WHERE id = p_book_id
FOR UPDATE;  -- Блокирует запись для предотвращения гонок
```

### 4. Ограничения на уровне БД

```sql
CHECK (available_copies >= 0)
CHECK (available_copies <= total_copies)
CHECK (status IN ('ACTIVE', 'RETURNED', 'OVERDUE'))
```

---

## 🎨 Особенности архитектуры

### 1. DTO для каждой операции

Отдельные классы для запросов и ответов:
- `BorrowBookRequest` - запрос на выдачу
- `BorrowBookResponse` - ответ с результатом
- `ReturnBookResponse` - результат возврата
- `PopularBookDto`, `DebtorDto`, `ReaderHistoryDto` - для статистики

### 2. Разделение CRUD и хранимых процедур

**BookController, ReaderController:**
- Простые CRUD операции через JPA
- Создание, чтение, обновление, удаление

**LibraryController:**
- Сложные операции через хранимые процедуры
- Транзакционная логика в БД
- Статистика и аналитика

### 3. Validation

Входные данные валидируются на уровне DTO:

```java
@NotNull(message = "ID книги обязателен")
private Long bookId;

@Min(value = 1, message = "Минимальный срок выдачи - 1 день")
private Integer loanDays = 14;
```

---

## 🚀 Преимущества использования хранимых процедур

### 1. Производительность
- Меньше сетевых вызовов между приложением и БД
- Выполнение всей логики на стороне БД
- Оптимизация запросов планировщиком PostgreSQL

### 2. Атомарность
- Все операции выполняются в одной транзакции
- Предотвращение race conditions
- Консистентность данных

### 3. Переиспользование
- Одна процедура может вызываться из разных приложений
- Централизованная бизнес-логика
- Легкость изменения логики без перекомпиляции приложения

### 4. Безопасность
- Защита от SQL-инъекций
- Параметризованные запросы
- Контроль прав доступа на уровне БД

---

## 📊 Примеры использования

### Сценарий 1: Выдача книги с проверками

```bash
# 1. Попытка выдать несуществующую книгу
curl -X POST http://localhost:8080/api/library/borrow \
  -H "Content-Type: application/json" \
  -d '{"bookId": 999, "readerId": 1, "loanDays": 14}'

# Ответ: {"loanId": null, "message": "Книга не найдена", "success": false}

# 2. Успешная выдача
curl -X POST http://localhost:8080/api/library/borrow \
  -H "Content-Type: application/json" \
  -d '{"bookId": 1, "readerId": 1, "loanDays": 14}'

# Ответ: {"loanId": 1, "message": "Книга успешно выдана", "dueDate": "...", "success": true}

# 3. Попытка выдать ту же книгу еще раз
curl -X POST http://localhost:8080/api/library/borrow \
  -H "Content-Type: application/json" \
  -d '{"bookId": 1, "readerId": 1, "loanDays": 14}'

# Ответ: {"loanId": null, "message": "У читателя уже есть эта книга", "success": false}
```

### Сценарий 2: Возврат с штрафом

```bash
# Возврат книги с просрочкой (штраф 10 руб/день)
curl -X POST http://localhost:8080/api/library/return/1?finePerDay=10.00

# Ответ: {"success": true, "message": "Книга возвращена с просрочкой 5 дней", "fineAmount": 50.00}
```

### Сценарий 3: Аналитика

```bash
# Получить топ-3 популярных книг
curl http://localhost:8080/api/library/popular-books?limit=3

# Получить всех должников
curl http://localhost:8080/api/library/debtors

# Посмотреть историю читателя
curl http://localhost:8080/api/library/reader-history/1
```

---

## 🧪 Тестирование

### Ручное тестирование через curl

Используйте примеры из `api-examples.http` или `README.md`

### Тестирование через IntelliJ IDEA

Откройте файл `api-examples.http` в IntelliJ IDEA и выполняйте запросы напрямую из IDE.

### Unit тесты (можно добавить)

```java
@SpringBootTest
class StoredProcedureServiceTest {
    @Test
    void testBorrowBook() {
        // Arrange
        BorrowBookRequest request = new BorrowBookRequest(1L, 1L, 14);

        // Act
        BorrowBookResponse response = service.borrowBook(request);

        // Assert
        assertTrue(response.isSuccess());
        assertNotNull(response.getLoanId());
    }
}
```

---

## 🔮 Дальнейшее развитие

### Идеи для расширения:

1. **Резервирование книг**
   - Процедура `reserve_book()`
   - Таблица `book_reservations`

2. **Уведомления**
   - Процедура `get_notifications()`
   - Напоминания о возврате

3. **Категории книг**
   - Таблица `categories`
   - Статистика по категориям

4. **Рейтинг книг**
   - Таблица `book_ratings`
   - Процедура `get_top_rated_books()`

5. **История штрафов**
   - Таблица `fines`
   - Процедура `pay_fine()`

6. **Scheduled задачи**
   - Автоматический вызов `update_overdue_status()` по расписанию
   - Email уведомления должникам

---

## 📚 Изученные концепции

В этом проекте вы можете изучить:

✅ Создание хранимых процедур в PostgreSQL
✅ Вызов процедур из Spring Boot через JdbcTemplate
✅ Работа с транзакциями
✅ Обработка ResultSet и маппинг в DTO
✅ Использование `FOR UPDATE` для блокировок
✅ Агрегатные функции (COUNT, SUM, COALESCE)
✅ JOIN запросы в процедурах
✅ Валидация данных на уровне БД
✅ REST API design
✅ Spring Boot архитектура

---

## 💡 Заключение

Этот проект демонстрирует реальное применение хранимых процедур PostgreSQL в современном Spring Boot приложении. Вы можете использовать его как:

- 📖 Учебный материал для изучения хранимых процедур
- 🎯 Базу для собственного проекта
- 💼 Пример для портфолио
- 🔧 Референс для реальных задач

Удачи в изучении! 🚀
