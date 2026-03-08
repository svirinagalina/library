package ru.adventacademy.library.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BorrowBookResponse {
    private Long loanId;
    private String message;
    private LocalDateTime dueDate;
    private boolean success;
}
