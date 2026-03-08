package ru.adventacademy.library.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.adventacademy.library.entity.Reader;
import ru.adventacademy.library.repository.ReaderRepository;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReaderService {

    private final ReaderRepository readerRepository;

    @Transactional(readOnly = true)
    public List<Reader> getAllReaders() {
        return readerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Reader getReaderById(Long id) {
        return readerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Читатель не найден с ID: " + id));
    }

    @Transactional
    public Reader createReader(Reader reader) {
        reader.setRegistrationDate(LocalDateTime.now());
        reader.setIsActive(true);
        log.info("Creating new reader: {} {}", reader.getFirstName(), reader.getLastName());
        return readerRepository.save(reader);
    }

    @Transactional
    public Reader updateReader(Long id, Reader readerDetails) {
        Reader reader = getReaderById(id);

        reader.setFirstName(readerDetails.getFirstName());
        reader.setLastName(readerDetails.getLastName());
        reader.setEmail(readerDetails.getEmail());
        reader.setPhone(readerDetails.getPhone());
        reader.setIsActive(readerDetails.getIsActive());

        log.info("Updating reader with ID: {}", id);
        return readerRepository.save(reader);
    }

    @Transactional
    public void deleteReader(Long id) {
        Reader reader = getReaderById(id);
        log.info("Deleting reader with ID: {}", id);
        readerRepository.delete(reader);
    }
}
