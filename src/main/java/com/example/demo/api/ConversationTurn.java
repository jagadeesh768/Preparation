package com.example.demo.api;

import java.util.List;

public record ConversationTurn(
        String role,
        String device,
        String content,
        List<Citation> citations
) {
}
