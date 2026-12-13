package com.example.demo.data;

import com.example.demo.api.Citation;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "instrument_conversation_history")
public record ConversationHistoryDocument(
        @Id String id,
        String conversationId,
        String role,
        String device,
        String content,
        List<Citation> citations,
        Instant createdAt
) {
}
