package ru.adventacademy.library.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.adventacademy.library.entity.BookLoan;

@Repository
public interface BookLoanRepository extends JpaRepository<BookLoan, Long> {
}
