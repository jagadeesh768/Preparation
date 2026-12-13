package com.example.demo.service;

import com.example.demo.api.Citation;
import com.example.demo.api.ConversationTurn;
import com.example.demo.data.ConversationHistoryDocument;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

@Repository
public class ConversationHistoryRepository {
    private static final TypeReference<List<Citation>> CITATION_LIST = new TypeReference<>() {};

    private final MongoTemplate mongoTemplate;
    private final ObjectMapper objectMapper;

    public ConversationHistoryRepository(
            MongoTemplate mongoTemplate,
            ObjectMapper objectMapper
    ) {
        this.mongoTemplate = mongoTemplate;
        this.objectMapper = objectMapper;
    }

    public void saveTurn(
            String conversationId,
            String role,
            String device,
            String content,
            String citationsJson
    ) {
        try {
            List<Citation> citations = objectMapper.readValue(citationsJson, CITATION_LIST);
            mongoTemplate.insert(new ConversationHistoryDocument(
                    UUID.randomUUID().toString(),
                    conversationId,
                    role,
                    device,
                    content,
                    citations,
                    Instant.now()
            ));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Citation data must be valid JSON", exception);
        }
    }

    public List<ConversationTurn> findTurns(String conversationId) {
        Query query = Query.query(Criteria.where("conversationId").is(conversationId))
                .with(Sort.by(Sort.Direction.ASC, "createdAt", "id"))
                .limit(200);

        return mongoTemplate.find(query, ConversationHistoryDocument.class)
                .stream()
                .map(turn -> new ConversationTurn(
                        turn.role(),
                        turn.device(),
                        turn.content(),
                        turn.citations()
                ))
                .toList();
    }
}
