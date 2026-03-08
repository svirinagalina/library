-- Создание базы данных (выполнить отдельно)
-- CREATE DATABASE library_db;

-- Таблица читателей
CREATE TABLE IF NOT EXISTS readers (
    id SERIAL PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    phone VARCHAR(20),
    registration_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT true
);

-- Таблица книг
CREATE TABLE IF NOT EXISTS books (
    id SERIAL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    author VARCHAR(200) NOT NULL,
    isbn VARCHAR(20) UNIQUE,
    total_copies INT NOT NULL DEFAULT 1,
    available_copies INT NOT NULL DEFAULT 1,
    publication_year INT,
    CHECK (available_copies >= 0),
    CHECK (available_copies <= total_copies)
);

-- Таблица выдачи книг
CREATE TABLE IF NOT EXISTS book_loans (
    id SERIAL PRIMARY KEY,
    book_id INT NOT NULL REFERENCES books(id),
    reader_id INT NOT NULL REFERENCES readers(id),
    loan_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    due_date TIMESTAMP NOT NULL,
    return_date TIMESTAMP,
    fine_amount DECIMAL(10, 2) DEFAULT 0,
    status VARCHAR(20) DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'RETURNED', 'OVERDUE'))
);

-- Индексы для улучшения производительности
CREATE INDEX IF NOT EXISTS idx_book_loans_status ON book_loans(status);
CREATE INDEX IF NOT EXISTS idx_book_loans_reader ON book_loans(reader_id);
CREATE INDEX IF NOT EXISTS idx_book_loans_book ON book_loans(book_id);

-- ================================
-- ХРАНИМЫЕ ПРОЦЕДУРЫ
-- ================================

-- 1. Процедура выдачи книги
CREATE OR REPLACE FUNCTION borrow_book(
    p_book_id INT,
    p_reader_id INT,
    p_loan_days INT DEFAULT 14
) RETURNS TABLE(
    loan_id INT,
    message VARCHAR,
    due_date TIMESTAMP
) AS $$
DECLARE
    v_available_copies INT;
    v_reader_active BOOLEAN;
    v_loan_id INT;
    v_due_date TIMESTAMP;
BEGIN
    -- Проверяем активность читателя
    SELECT is_active INTO v_reader_active FROM readers WHERE id = p_reader_id;
    IF NOT FOUND THEN
        RETURN QUERY SELECT NULL::INT, 'Читатель не найден'::VARCHAR, NULL::TIMESTAMP;
        RETURN;
    END IF;

    IF NOT v_reader_active THEN
        RETURN QUERY SELECT NULL::INT, 'Читатель неактивен'::VARCHAR, NULL::TIMESTAMP;
        RETURN;
    END IF;

    -- Проверяем наличие книги
    SELECT available_copies INTO v_available_copies FROM books WHERE id = p_book_id FOR UPDATE;
    IF NOT FOUND THEN
        RETURN QUERY SELECT NULL::INT, 'Книга не найдена'::VARCHAR, NULL::TIMESTAMP;
        RETURN;
    END IF;

    IF v_available_copies <= 0 THEN
        RETURN QUERY SELECT NULL::INT, 'Нет доступных экземпляров'::VARCHAR, NULL::TIMESTAMP;
        RETURN;
    END IF;

    -- Проверяем, нет ли у читателя этой же книги на руках
    IF EXISTS (
        SELECT 1 FROM book_loans
        WHERE book_id = p_book_id
        AND reader_id = p_reader_id
        AND status = 'ACTIVE'
    ) THEN
        RETURN QUERY SELECT NULL::INT, 'У читателя уже есть эта книга'::VARCHAR, NULL::TIMESTAMP;
        RETURN;
    END IF;

    -- Вычисляем дату возврата
    v_due_date := CURRENT_TIMESTAMP + (p_loan_days || ' days')::INTERVAL;

    -- Создаем запись о выдаче
    INSERT INTO book_loans (book_id, reader_id, due_date)
    VALUES (p_book_id, p_reader_id, v_due_date)
    RETURNING id INTO v_loan_id;

    -- Уменьшаем количество доступных экземпляров
    UPDATE books SET available_copies = available_copies - 1 WHERE id = p_book_id;

    RETURN QUERY SELECT v_loan_id, 'Книга успешно выдана'::VARCHAR, v_due_date;
END;
$$ LANGUAGE plpgsql;

-- 2. Процедура возврата книги с расчетом штрафа
CREATE OR REPLACE FUNCTION return_book(
    p_loan_id INT,
    p_fine_per_day DECIMAL DEFAULT 10.00
) RETURNS TABLE(
    success BOOLEAN,
    message VARCHAR,
    fine_amount DECIMAL
) AS $$
DECLARE
    v_book_id INT;
    v_due_date TIMESTAMP;
    v_status VARCHAR;
    v_days_overdue INT;
    v_fine DECIMAL := 0;
BEGIN
    -- Получаем информацию о выдаче
    SELECT book_id, due_date, book_loans.status
    INTO v_book_id, v_due_date, v_status
    FROM book_loans
    WHERE id = p_loan_id;

    IF NOT FOUND THEN
        RETURN QUERY SELECT false, 'Запись о выдаче не найдена'::VARCHAR, 0::DECIMAL;
        RETURN;
    END IF;

    IF v_status = 'RETURNED' THEN
        RETURN QUERY SELECT false, 'Книга уже возвращена'::VARCHAR, 0::DECIMAL;
        RETURN;
    END IF;

    -- Рассчитываем штраф за просрочку
    v_days_overdue := GREATEST(0, EXTRACT(DAY FROM CURRENT_TIMESTAMP - v_due_date)::INT);
    IF v_days_overdue > 0 THEN
        v_fine := v_days_overdue * p_fine_per_day;
    END IF;

    -- Обновляем запись о выдаче
    UPDATE book_loans
    SET return_date = CURRENT_TIMESTAMP,
        status = 'RETURNED',
        fine_amount = v_fine
    WHERE id = p_loan_id;

    -- Увеличиваем количество доступных экземпляров
    UPDATE books SET available_copies = available_copies + 1 WHERE id = v_book_id;

    IF v_fine > 0 THEN
        RETURN QUERY SELECT true,
            'Книга возвращена с просрочкой ' || v_days_overdue || ' дней'::VARCHAR,
            v_fine;
    ELSE
        RETURN QUERY SELECT true, 'Книга успешно возвращена'::VARCHAR, 0::DECIMAL;
    END IF;
END;
$$ LANGUAGE plpgsql;

-- 3. Процедура обновления статуса просроченных книг
CREATE OR REPLACE FUNCTION update_overdue_status()
RETURNS TABLE(updated_count INT) AS $$
DECLARE
    v_count INT;
BEGIN
    UPDATE book_loans
    SET status = 'OVERDUE'
    WHERE status = 'ACTIVE'
    AND due_date < CURRENT_TIMESTAMP;

    GET DIAGNOSTICS v_count = ROW_COUNT;
    RETURN QUERY SELECT v_count;
END;
$$ LANGUAGE plpgsql;

-- 4. Функция получения статистики по популярным книгам
CREATE OR REPLACE FUNCTION get_popular_books(p_limit INT DEFAULT 10)
RETURNS TABLE(
    book_id INT,
    title VARCHAR,
    author VARCHAR,
    borrow_count BIGINT
) AS $$
BEGIN
    RETURN QUERY
    SELECT
        b.id,
        b.title,
        b.author,
        COUNT(bl.id) as borrow_count
    FROM books b
    LEFT JOIN book_loans bl ON b.id = bl.book_id
    GROUP BY b.id, b.title, b.author
    ORDER BY borrow_count DESC
    LIMIT p_limit;
END;
$$ LANGUAGE plpgsql;

-- 5. Функция получения должников
CREATE OR REPLACE FUNCTION get_debtors()
RETURNS TABLE(
    reader_id INT,
    first_name VARCHAR,
    last_name VARCHAR,
    email VARCHAR,
    overdue_books BIGINT,
    total_fine DECIMAL
) AS $$
BEGIN
    RETURN QUERY
    SELECT
        r.id,
        r.first_name,
        r.last_name,
        r.email,
        COUNT(bl.id) as overdue_books,
        COALESCE(SUM(bl.fine_amount), 0) as total_fine
    FROM readers r
    JOIN book_loans bl ON r.id = bl.reader_id
    WHERE bl.status IN ('OVERDUE', 'ACTIVE')
    AND bl.due_date < CURRENT_TIMESTAMP
    GROUP BY r.id, r.first_name, r.last_name, r.email
    ORDER BY total_fine DESC;
END;
$$ LANGUAGE plpgsql;

-- 6. Функция получения истории читателя
CREATE OR REPLACE FUNCTION get_reader_history(p_reader_id INT)
RETURNS TABLE(
    loan_id INT,
    book_title VARCHAR,
    book_author VARCHAR,
    loan_date TIMESTAMP,
    due_date TIMESTAMP,
    return_date TIMESTAMP,
    status VARCHAR,
    fine_amount DECIMAL
) AS $$
BEGIN
    RETURN QUERY
    SELECT
        bl.id,
        b.title,
        b.author,
        bl.loan_date,
        bl.due_date,
        bl.return_date,
        bl.status,
        bl.fine_amount
    FROM book_loans bl
    JOIN books b ON bl.book_id = b.id
    WHERE bl.reader_id = p_reader_id
    ORDER BY bl.loan_date DESC;
END;
$$ LANGUAGE plpgsql;
