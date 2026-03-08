package ru.adventacademy.library.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReturnBookResponse {
    private boolean success;
    private String message;
    private BigDecimal fineAmount;
}
