package com.example.demo.api;

import com.example.demo.service.DatasheetIngestionService;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/datasheets")
public class DatasheetController {
    private final DatasheetIngestionService ingestionService;

    public DatasheetController(DatasheetIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<IngestionResponse> upload(
            @RequestPart("file") FilePart file,
            @RequestParam(required = false) String device
    ) {
        return ingestionService.ingest(file, device);
    }
}
