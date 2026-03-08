package ru.adventacademy.library.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.adventacademy.library.dto.*;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoredProcedureService {

    private final JdbcTemplate jdbcTemplate;

    /**
     * Вызов хранимой процедуры для выдачи книги
     */
    @Transactional
    public BorrowBookResponse borrowBook(BorrowBookRequest request) {
        log.info("Calling stored procedure borrow_book for bookId={}, readerId={}",
                request.getBookId(), request.getReaderId());

        String sql = "SELECT * FROM borrow_book(?, ?, ?)";

        return jdbcTemplate.queryForObject(sql, this::mapToBorrowBookResponse,
                request.getBookId(),
                request.getReaderId(),
                request.getLoanDays());
    }

    /**
     * Вызов хранимой процедуры для возврата книги
     */
    @Transactional
    public ReturnBookResponse returnBook(Long loanId, BigDecimal finePerDay) {
        log.info("Calling stored procedure return_book for loanId={}", loanId);

        String sql = "SELECT * FROM return_book(?, ?)";

        return jdbcTemplate.queryForObject(sql, this::mapToReturnBookResponse,
                loanId,
                finePerDay);
    }

    /**
     * Обновление статуса просроченных книг
     */
    @Transactional
    public Integer updateOverdueStatus() {
        log.info("Calling stored procedure update_overdue_status");

        String sql = "SELECT * FROM update_overdue_status()";

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> rs.getInt("updated_count"));
    }

    /**
     * Получение популярных книг
     */
    public List<PopularBookDto> getPopularBooks(Integer limit) {
        log.info("Calling stored procedure get_popular_books with limit={}", limit);

        String sql = "SELECT * FROM get_popular_books(?)";

        return jdbcTemplate.query(sql, this::mapToPopularBookDto, limit);
    }

    /**
     * Получение списка должников
     */
    public List<DebtorDto> getDebtors() {
        log.info("Calling stored procedure get_debtors");

        String sql = "SELECT * FROM get_debtors()";

        return jdbcTemplate.query(sql, this::mapToDebtorDto);
    }

    /**
     * Получение истории читателя
     */
    public List<ReaderHistoryDto> getReaderHistory(Long readerId) {
        log.info("Calling stored procedure get_reader_history for readerId={}", readerId);

        String sql = "SELECT * FROM get_reader_history(?)";

        return jdbcTemplate.query(sql, this::mapToReaderHistoryDto, readerId);
    }

    // Маппинг результатов запросов

    private BorrowBookResponse mapToBorrowBookResponse(ResultSet rs, int rowNum) throws SQLException {
        Integer loanId = (Integer) rs.getObject("loan_id");
        String message = rs.getString("message");
        Timestamp dueDate = rs.getTimestamp("due_date");

        BorrowBookResponse response = new BorrowBookResponse();
        response.setLoanId(loanId != null ? loanId.longValue() : null);
        response.setMessage(message);
        response.setDueDate(dueDate != null ? dueDate.toLocalDateTime() : null);
        response.setSuccess(loanId != null);

        return response;
    }

    private ReturnBookResponse mapToReturnBookResponse(ResultSet rs, int rowNum) throws SQLException {
        return new ReturnBookResponse(
                rs.getBoolean("success"),
                rs.getString("message"),
                rs.getBigDecimal("fine_amount")
        );
    }

    private PopularBookDto mapToPopularBookDto(ResultSet rs, int rowNum) throws SQLException {
        return new PopularBookDto(
                rs.getLong("book_id"),
                rs.getString("title"),
                rs.getString("author"),
                rs.getLong("borrow_count")
        );
    }

    private DebtorDto mapToDebtorDto(ResultSet rs, int rowNum) throws SQLException {
        return new DebtorDto(
                rs.getLong("reader_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("email"),
                rs.getLong("overdue_books"),
                rs.getBigDecimal("total_fine")
        );
    }

    private ReaderHistoryDto mapToReaderHistoryDto(ResultSet rs, int rowNum) throws SQLException {
        Timestamp loanDate = rs.getTimestamp("loan_date");
        Timestamp dueDate = rs.getTimestamp("due_date");
        Timestamp returnDate = rs.getTimestamp("return_date");

        return new ReaderHistoryDto(
                rs.getLong("loan_id"),
                rs.getString("book_title"),
                rs.getString("book_author"),
                loanDate != null ? loanDate.toLocalDateTime() : null,
                dueDate != null ? dueDate.toLocalDateTime() : null,
                returnDate != null ? returnDate.toLocalDateTime() : null,
                rs.getString("status"),
                rs.getBigDecimal("fine_amount")
        );
    }
}
