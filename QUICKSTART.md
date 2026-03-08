# Быстрый старт

## Шаг 1: Установка PostgreSQL

Если PostgreSQL не установлен:

### MacOS
```bash
brew install postgresql@14
brew services start postgresql@14
```

### Ubuntu/Debian
```bash
sudo apt update
sudo apt install postgresql postgresql-contrib
sudo systemctl start postgresql
```

### Windows
Скачайте и установите PostgreSQL с официального сайта: https://www.postgresql.org/download/

## Шаг 2: Создание базы данных

```bash
# Подключитесь к PostgreSQL
psql -U postgres

# Создайте базу данных
CREATE DATABASE library_db;

# Выйдите
\q
```

## Шаг 3: Настройка приложения

Отредактируйте `src/main/resources/application.properties`:

```properties
spring.datasource.username=ваш_пользователь
spring.datasource.password=ваш_пароль
```

## Шаг 4: Инициализация БД

```bash
# Из корневой директории проекта
psql -U postgres -d library_db -f src/main/resources/schema.sql
psql -U postgres -d library_db -f src/main/resources/data.sql
```

## Шаг 5: Запуск приложения

```bash
./gradlew bootRun
```

## Шаг 6: Проверка работы

Откройте в браузере или используйте curl:

```bash
# Получить все книги
curl http://localhost:8080/api/books

# Получить популярные книги (хранимая процедура)
curl http://localhost:8080/api/library/popular-books
```

## Тестовый сценарий

### 1. Выдать книгу читателю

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

### 2. Проверить популярные книги

```bash
curl http://localhost:8080/api/library/popular-books?limit=3
```

### 3. Вернуть книгу

```bash
curl -X POST http://localhost:8080/api/library/return/1?finePerDay=10.00
```

### 4. Посмотреть историю читателя

```bash
curl http://localhost:8080/api/library/reader-history/1
```

### 5. Проверить должников

```bash
curl http://localhost:8080/api/library/debtors
```

## Структура хранимых процедур

Все хранимые процедуры находятся в файле `src/main/resources/schema.sql`:

- `borrow_book()` - Выдача книги с проверками
- `return_book()` - Возврат книги с расчетом штрафа
- `update_overdue_status()` - Обновление просроченных
- `get_popular_books()` - Статистика популярных книг
- `get_debtors()` - Список должников
- `get_reader_history()` - История читателя

## Устранение проблем

### База данных не найдена
```bash
# Убедитесь, что база создана
psql -U postgres -c "\l" | grep library_db
```

### Ошибка подключения к БД
Проверьте `application.properties` и убедитесь, что PostgreSQL запущен:
```bash
# MacOS
brew services list | grep postgresql

# Linux
sudo systemctl status postgresql
```

### Процедуры не найдены
Убедитесь, что выполнили `schema.sql`:
```bash
psql -U postgres -d library_db -c "\df" | grep borrow_book
```

## Следующие шаги

1. Изучите API endpoints в `README.md`
2. Посмотрите примеры запросов в `api-examples.http`
3. Изучите код хранимых процедур в `schema.sql`
4. Модифицируйте процедуры под свои нужды
