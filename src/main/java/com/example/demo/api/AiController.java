package com.example.demo.api;

import com.example.demo.service.AiAnswerService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private static final Logger log = LoggerFactory.getLogger(AiController.class);

    private final AiAnswerService aiAnswerService;

    public AiController(AiAnswerService aiAnswerService) {
        this.aiAnswerService = aiAnswerService;
    }

    @PostMapping(value = "/answers", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> answer(@Valid @RequestBody AskRequest request) {
        String requestId = UUID.randomUUID().toString();

        return aiAnswerService.answer(request)
                .onErrorResume(error -> {
                    log.error("AI stream failed; requestId={}", requestId, error);
                    return Flux.just(ServerSentEvent.builder(
                                    "The answer could not be completed. Reference: " + requestId)
                            .event("error")
                            .build());
                });
    }
}
