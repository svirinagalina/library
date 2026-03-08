package ru.adventacademy.library.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PopularBookDto {
    private Long bookId;
    private String title;
    private String author;
    private Long borrowCount;
}
