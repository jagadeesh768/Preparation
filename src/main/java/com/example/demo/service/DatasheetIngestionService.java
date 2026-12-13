package com.example.demo.service;

import com.example.demo.api.IngestionResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Service
public class DatasheetIngestionService {
    private static final int MAX_BYTES = 20 * 1024 * 1024;

    private final VectorStore vectorStore;

    public DatasheetIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public Mono<IngestionResponse> ingest(FilePart file, String device) {
        return DataBufferUtils.join(file.content(), MAX_BYTES)
                .map(DatasheetIngestionService::copyAndRelease)
                .flatMap(bytes -> Mono.fromCallable(
                                () -> indexPdf(bytes, file.filename(), device))
                        .subscribeOn(Schedulers.boundedElastic()))
                .onErrorMap(DataBufferLimitException.class,
                        error -> new ResponseStatusException(
                                HttpStatus.PAYLOAD_TOO_LARGE,
                                "PDF must be no larger than 20 MB",
                                error));
    }

    private IngestionResponse indexPdf(byte[] bytes, String originalFilename, String device) {
        if (bytes.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PDF is empty");
        }

        String header = new String(bytes, 0, Math.min(bytes.length, 1024),
                StandardCharsets.ISO_8859_1);
        if (!header.contains("%PDF-")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The uploaded file is not a valid PDF");
        }

        String filename = safeFilename(originalFilename);
        String documentId = UUID.randomUUID().toString();
        ByteArrayResource resource = new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };

        List<Document> pages = new PagePdfDocumentReader(resource).get();
        List<Document> taggedPages = new ArrayList<>(pages.size());

        for (Document page : pages) {
            Map<String, Object> metadata = new HashMap<>(page.getMetadata());
            metadata.put("source", filename);
            metadata.put("title", filename);
            metadata.put("document_id", documentId);
            if (device != null && !device.isBlank()) {
                metadata.put("device", device.trim());
            }
            taggedPages.add(new Document(page.getText(), metadata));
        }

        List<Document> chunks = new TokenTextSplitter().split(taggedPages);
        if (chunks.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "No readable text was found in the PDF");
        }

        vectorStore.add(chunks);
        return new IngestionResponse(filename, documentId, chunks.size());
    }

    private static byte[] copyAndRelease(DataBuffer buffer) {
        try {
            byte[] bytes = new byte[buffer.readableByteCount()];
            buffer.read(bytes);
            return bytes;
        } finally {
            DataBufferUtils.release(buffer);
        }
    }

    private static String safeFilename(String original) {
        if (original == null || original.isBlank()) {
            return "datasheet.pdf";
        }

        String basename = original.replace('\\', '/');
        basename = basename.substring(basename.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}]", "");
        return basename.length() > 160 ? basename.substring(0, 160) : basename;
    }
}
