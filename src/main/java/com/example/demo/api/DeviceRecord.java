package com.example.demo.api;

public record DeviceRecord(
        String slug,
        String name,
        String category,
        String manufacturer,
        String model,
        String summary,
        String manualUrl
) {
}
