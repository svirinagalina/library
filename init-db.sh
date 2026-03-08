#!/bin/bash

# Скрипт для инициализации базы данных Library System

echo "=================================="
echo "Library System - Database Setup"
echo "=================================="
echo ""

# Проверка аргументов
DB_USER=${1:-postgres}
DB_NAME="library_db"

echo "Using PostgreSQL user: $DB_USER"
echo "Database name: $DB_NAME"
echo ""

# Проверка, что PostgreSQL запущен
if ! command -v psql &> /dev/null; then
    echo "❌ Ошибка: PostgreSQL не установлен или не найден в PATH"
    exit 1
fi

echo "✅ PostgreSQL найден"
echo ""

# Создание базы данных
echo "📦 Создание базы данных $DB_NAME..."
psql -U "$DB_USER" -c "CREATE DATABASE $DB_NAME;" 2>/dev/null

if [ $? -eq 0 ]; then
    echo "✅ База данных создана"
else
    echo "⚠️  База данных уже существует или произошла ошибка"
fi
echo ""

# Создание таблиц и хранимых процедур
echo "📋 Создание таблиц и хранимых процедур..."
psql -U "$DB_USER" -d "$DB_NAME" -f src/main/resources/schema.sql

if [ $? -eq 0 ]; then
    echo "✅ Схема БД создана успешно"
else
    echo "❌ Ошибка при создании схемы"
    exit 1
fi
echo ""

# Загрузка тестовых данных
echo "📊 Загрузка тестовых данных..."
psql -U "$DB_USER" -d "$DB_NAME" -f src/main/resources/data.sql

if [ $? -eq 0 ]; then
    echo "✅ Тестовые данные загружены"
else
    echo "❌ Ошибка при загрузке данных"
    exit 1
fi
echo ""

# Проверка созданных объектов
echo "🔍 Проверка созданных объектов..."
echo ""

echo "Таблицы:"
psql -U "$DB_USER" -d "$DB_NAME" -c "\dt" | grep -E "readers|books|book_loans"

echo ""
echo "Хранимые процедуры:"
psql -U "$DB_USER" -d "$DB_NAME" -c "\df" | grep -E "borrow_book|return_book|get_popular_books|get_debtors|get_reader_history|update_overdue"

echo ""
echo "=================================="
echo "✅ Инициализация завершена!"
echo "=================================="
echo ""
echo "Теперь вы можете запустить приложение:"
echo "./gradlew bootRun"
echo ""
echo "Или использовать:"
echo "./gradlew build && java -jar build/libs/library-system-0.0.1-SNAPSHOT.jar"
