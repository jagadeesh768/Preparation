package com.example.demo.data;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "instrument_devices")
public record DeviceDocument(
        @Id String slug,
        String name,
        String category,
        String manufacturer,
        String model,
        String summary,
        String manualUrl
) {
}
