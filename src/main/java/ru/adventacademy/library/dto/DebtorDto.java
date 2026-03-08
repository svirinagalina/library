package ru.adventacademy.library.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DebtorDto {
    private Long readerId;
    private String firstName;
    private String lastName;
    private String email;
    private Long overdueBooks;
    private BigDecimal totalFine;
}
