package ru.adventacademy.library.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BorrowBookRequest {

    @NotNull(message = "ID книги обязателен")
    private Long bookId;

    @NotNull(message = "ID читателя обязателен")
    private Long readerId;

    @Min(value = 1, message = "Минимальный срок выдачи - 1 день")
    private Integer loanDays = 14;
}
