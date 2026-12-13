package com.example.demo.api;

public record IngestionResponse(String filename, String documentId, int chunksIndexed) {
}
