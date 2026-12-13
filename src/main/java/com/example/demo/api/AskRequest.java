package com.example.demo.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AskRequest(
        @Size(max = 64) String conversationId,
        @Size(max = 200) String device,
        @NotBlank @Size(max = 8000) String question
) {
}
