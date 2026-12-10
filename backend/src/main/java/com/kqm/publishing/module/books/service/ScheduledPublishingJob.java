package com.kqm.publishing.module.books.service;

import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class ScheduledPublishingJob {
    private final BookMongoRepository bookRepo;

    public ScheduledPublishingJob(BookMongoRepository bookRepo) {
        this.bookRepo = bookRepo;
    }

    @Scheduled(fixedDelay = 60_000)
    public void publishDueScheduledBooks() {
        try {
            List<BookDoc> due = bookRepo.findByStatusAndScheduledPublishAtBefore("SCHEDULED", Instant.now());
            for (BookDoc book : due) {
                book.setStatus("PUBLISHED");
                book.setUpdatedAt(Instant.now());
                bookRepo.save(book);
            }
        } catch (Exception ignored) {
            // Mongo offline in local test mode
        }
    }
}
