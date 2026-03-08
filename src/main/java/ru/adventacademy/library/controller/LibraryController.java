package ru.adventacademy.library.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.adventacademy.library.dto.*;
import ru.adventacademy.library.service.StoredProcedureService;

import java.math.BigDecimal;
import java.util.List;

/**
 * Контроллер для операций с библиотекой через хранимые процедуры
 */
@RestController
@RequestMapping("/api/library")
@RequiredArgsConstructor
public class LibraryController {

    private final StoredProcedureService storedProcedureService;

    /**
     * Выдать книгу читателю (через хранимую процедуру)
     */
    @PostMapping("/borrow")
    public ResponseEntity<BorrowBookResponse> borrowBook(
            @Valid @RequestBody BorrowBookRequest request) {
        BorrowBookResponse response = storedProcedureService.borrowBook(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Вернуть книгу (через хранимую процедуру)
     */
    @PostMapping("/return/{loanId}")
    public ResponseEntity<ReturnBookResponse> returnBook(
            @PathVariable Long loanId,
            @RequestParam(defaultValue = "10.00") BigDecimal finePerDay) {
        ReturnBookResponse response = storedProcedureService.returnBook(loanId, finePerDay);
        return ResponseEntity.ok(response);
    }

    /**
     * Обновить статус просроченных книг (через хранимую процедуру)
     */
    @PostMapping("/update-overdue")
    public ResponseEntity<String> updateOverdueStatus() {
        Integer count = storedProcedureService.updateOverdueStatus();
        return ResponseEntity.ok("Обновлено записей: " + count);
    }

    /**
     * Получить список популярных книг (через хранимую процедуру)
     */
    @GetMapping("/popular-books")
    public ResponseEntity<List<PopularBookDto>> getPopularBooks(
            @RequestParam(defaultValue = "10") Integer limit) {
        List<PopularBookDto> books = storedProcedureService.getPopularBooks(limit);
        return ResponseEntity.ok(books);
    }

    /**
     * Получить список должников (через хранимую процедуру)
     */
    @GetMapping("/debtors")
    public ResponseEntity<List<DebtorDto>> getDebtors() {
        List<DebtorDto> debtors = storedProcedureService.getDebtors();
        return ResponseEntity.ok(debtors);
    }

    /**
     * Получить историю читателя (через хранимую процедуру)
     */
    @GetMapping("/reader-history/{readerId}")
    public ResponseEntity<List<ReaderHistoryDto>> getReaderHistory(@PathVariable Long readerId) {
        List<ReaderHistoryDto> history = storedProcedureService.getReaderHistory(readerId);
        return ResponseEntity.ok(history);
    }
}
