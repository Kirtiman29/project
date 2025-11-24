package com.shukla.chatbot_service.controller;

import com.shukla.chatbot_service.service.ChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5173"}) // allow both dev hosts
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest req) {
        String reply = chatService.ask(req.message());
        return ResponseEntity.ok(new ChatResponse(reply));
    }

    public static record ChatRequest(@NotBlank String message) { }

    public static record ChatResponse(String reply) { }
}
