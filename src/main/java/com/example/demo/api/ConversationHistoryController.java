package com.example.demo.api;

import com.example.demo.service.ConversationHistoryRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/history")
public class ConversationHistoryController {
    private final ConversationHistoryRepository historyRepository;

    public ConversationHistoryController(ConversationHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @GetMapping("/{conversationId}")
    public List<ConversationTurn> getConversation(@PathVariable String conversationId) {
        try {
            UUID.fromString(conversationId);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "conversationId must be a UUID");
        }
        return historyRepository.findTurns(conversationId);
    }
}
