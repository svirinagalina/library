package ru.adventacademy.library.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.adventacademy.library.entity.Reader;
import ru.adventacademy.library.service.ReaderService;

import java.util.List;

@RestController
@RequestMapping("/api/readers")
@RequiredArgsConstructor
public class ReaderController {

    private final ReaderService readerService;

    @GetMapping
    public ResponseEntity<List<Reader>> getAllReaders() {
        return ResponseEntity.ok(readerService.getAllReaders());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Reader> getReaderById(@PathVariable Long id) {
        return ResponseEntity.ok(readerService.getReaderById(id));
    }

    @PostMapping
    public ResponseEntity<Reader> createReader(@Valid @RequestBody Reader reader) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(readerService.createReader(reader));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Reader> updateReader(
            @PathVariable Long id,
            @Valid @RequestBody Reader reader) {
        return ResponseEntity.ok(readerService.updateReader(id, reader));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReader(@PathVariable Long id) {
        readerService.deleteReader(id);
        return ResponseEntity.noContent().build();
    }
}
