package com.kqm.publishing.module.content.service;

import com.kqm.publishing.infrastructure.persistence.mongo.document.BookContentVersionDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

// Fixed sample editions ship with the server and never replace a commercial upload.
public enum SampleEdition {
    INJURY("general-pathology-cellular-injury", "General Pathology: Cellular Injury & Adaptation", 4),
    CYTOLOGY("diagnostic-cytopathology-handbook", "Diagnostic Cytopathology Handbook", 2),
    HEMATOLOGY("clinical-hematology-marrow-atlas", "Clinical Hematology & Marrow Correlation", 3);

    public static final String PROVIDER = "bundled-sample";
    private final String slug;
    private final String title;
    private final int pages;

    SampleEdition(String slug, String title, int pages) {
        this.slug = slug;
        this.title = title;
        this.pages = pages;
    }

    public String id() { return "jss-sample-" + slug; }
    private String key() { return "samples/" + slug + ".pdf"; }

    private byte[] bytes() {
        try {
            return new ClassPathResource(key()).getContentAsByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public static byte[] read(BookContentVersionDoc version) {
        for (SampleEdition edition : values()) {
            if (edition.id().equals(version.getBookId()) && edition.key().equals(version.getObjectKey())) {
                return edition.bytes();
            }
        }
        throw new IllegalArgumentException("Unrecognized sample edition");
    }

    public void provision(BookMongoRepository books, BookContentVersionMongoRepository versions) {
        String versionId = id() + "-v1";
        if (versions.findById(versionId).isEmpty()) {
            byte[] data = bytes();
            BookContentVersionDoc version = new BookContentVersionDoc();
            version.setId(versionId);
            version.setBookId(id());
            version.setVersionNumber(1);
            version.setStorageProvider(PROVIDER);
            version.setObjectKey(key());
            version.setFormat("PDF");
            version.setPageCount(pages);
            version.setSizeBytes(data.length);
            try {
                version.setSha256(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)));
            } catch (NoSuchAlgorithmException ex) {
                throw new IllegalStateException(ex);
            }
            version.setActive(true);
            versions.save(version);
        }
        if (!books.existsById(id())) {
            BookDoc book = new BookDoc();
            book.setId(id());
            book.setSlug(id());
            book.setTitle(title + " (Sample)");
            book.setSynopsis("Sample edition for reading practice. " + pages + " pages.");
            book.setFormat("PDF");
            book.setPageCount(pages);
            book.setStatus("SAMPLE");
            book.setActiveContentVersionId(versionId);
            books.save(book);
        }
    }
}
