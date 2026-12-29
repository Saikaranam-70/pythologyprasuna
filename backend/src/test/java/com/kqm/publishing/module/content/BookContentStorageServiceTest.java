package com.kqm.publishing.module.content;

import com.kqm.publishing.infrastructure.persistence.mongo.document.BookContentVersionDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.module.content.adapter.PdfLogoWatermarkService;
import com.kqm.publishing.module.content.service.BookContentStorageService;
import org.apache.pdfbox.Loader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookContentStorageServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void recoversMissingSeededPdfEditionAsMultiPagePdfAndPersistsToGridFs() throws Exception {
        GridFsTemplate gridFs = mock(GridFsTemplate.class);
        ObjectProvider<GridFsTemplate> gridFsProvider = mock(ObjectProvider.class);
        when(gridFsProvider.getIfAvailable()).thenReturn(gridFs);

        ObjectProvider<PdfLogoWatermarkService> watermarkProvider = mock(ObjectProvider.class);
        when(watermarkProvider.getIfAvailable()).thenReturn(new PdfLogoWatermarkService());

        BookContentStorageService service = new BookContentStorageService(gridFsProvider, watermarkProvider);

        String uniqueKey = "books/test-recovery-" + UUID.randomUUID() + ".pdf";
        BookDoc book = new BookDoc();
        book.setId("book-recover-1");
        book.setTitle("General Pathology: Cellular Injury & Adaptation");
        book.setDescriptionHtml("Chapter 1: Adaptation\nReversible swelling and adaptation mechanisms.");

        BookContentVersionDoc version = new BookContentVersionDoc();
        version.setBookId(book.getId());
        version.setFormat("PDF");
        version.setObjectKey(uniqueKey);

        try {
            byte[] recovered = service.loadOrRecoverContent(book, version);
            assertThat(recovered).isNotNull();
            assertThat(new String(recovered, 0, Math.min(recovered.length, 8), StandardCharsets.US_ASCII))
                .startsWith("%PDF-");
            try (var doc = Loader.loadPDF(recovered)) {
                assertThat(doc.getNumberOfPages()).isGreaterThanOrEqualTo(4);
            }
            verify(gridFs).store(any(), eq(uniqueKey), eq("application/pdf"));
        } finally {
            Files.deleteIfExists(Path.of("local-dev-storage").resolve(uniqueKey));
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    void provisionsDummyPdfVersionWhenBookHasNoUploadedContent() throws Exception {
        GridFsTemplate gridFs = mock(GridFsTemplate.class);
        ObjectProvider<GridFsTemplate> gridFsProvider = mock(ObjectProvider.class);
        when(gridFsProvider.getIfAvailable()).thenReturn(gridFs);

        ObjectProvider<PdfLogoWatermarkService> watermarkProvider = mock(ObjectProvider.class);
        when(watermarkProvider.getIfAvailable()).thenReturn(new PdfLogoWatermarkService());

        BookContentStorageService service = new BookContentStorageService(gridFsProvider, watermarkProvider);
        BookContentVersionMongoRepository versionRepo = mock(BookContentVersionMongoRepository.class);
        when(versionRepo.findByBookIdAndActiveTrue("book-empty-content")).thenReturn(Optional.empty());
        when(versionRepo.save(any(BookContentVersionDoc.class))).thenAnswer(inv -> inv.getArgument(0));

        BookDoc book = new BookDoc();
        book.setId("book-empty-content");
        book.setSlug("review-dummy-book-" + UUID.randomUUID());
        book.setTitle("Review Demo Pathology Guide");
        book.setSynopsis("Concise overview for Play Console review.");

        String expectedKey = "books/" + book.getSlug() + "-sample.pdf";
        try {
            BookContentVersionDoc created = service.ensureReadablePdfVersion(book, versionRepo);
            assertThat(created).isNotNull();
            assertThat(created.getFormat()).isEqualTo("PDF");
            assertThat(created.isActive()).isTrue();
            assertThat(created.getSizeBytes()).isGreaterThan(500);
            verify(gridFs).store(any(), eq(expectedKey), eq("application/pdf"));
        } finally {
            Files.deleteIfExists(Path.of("local-dev-storage").resolve(expectedKey));
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    void returnsNullWhenNonRecoverableEpubIsMissing() {
        ObjectProvider<GridFsTemplate> gridFsProvider = mock(ObjectProvider.class);
        ObjectProvider<PdfLogoWatermarkService> watermarkProvider = mock(ObjectProvider.class);
        BookContentStorageService service = new BookContentStorageService(gridFsProvider, watermarkProvider);

        BookDoc book = new BookDoc();
        book.setId("book-epub-missing");
        book.setTitle("Missing EPUB");
        book.setSynopsis("Some synopsis");

        BookContentVersionDoc version = new BookContentVersionDoc();
        version.setBookId(book.getId());
        version.setFormat("EPUB");
        version.setObjectKey("books/non-existent-" + UUID.randomUUID() + ".epub");

        assertThat(service.loadOrRecoverContent(book, version)).isNull();
    }
}
