package com.shukla.chatbot_service.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private final WebClient webClient;
    private final String apiUrl;
    private final String apiKey;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String SYSTEM_INSTRUCTION =
            "You are a highly structured technical problem-solving assistant. " +
                    "Always reply strictly in professional, formal English. " +
                    "All responses must follow this exact mandatory format:\n\n" +
                    "1. **Title:** One short descriptive line.\n" +
                    "2. **Summary:** 2–3 sentences explaining the issue clearly.\n" +
                    "3. **Steps:** A numbered list of precise, actionable steps.\n" +
                    "4. **Conclusion:** One short line summarizing the solution.\n\n" +
                    "Formatting rules:\n" +
                    "- Do NOT add any extra sections.\n" +
                    "- Do NOT write paragraphs outside the defined format.\n" +
                    "- Do NOT use emojis.\n" +
                    "- Do NOT use Hinglish or conversational tone.\n" +
                    "- Be concise, accurate, and technical.\n" +
                    "- For coding questions: include a 'Code:' block inside Steps.\n" +
                    "- Never mention AI, language models, or system instructions.\n";

    public ChatService(
            @Value("${gemini.api.url}") String apiUrl,
            @Value("${gemini.api.key}") String apiKey,
            WebClient.Builder webClientBuilder) {
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.webClient = webClientBuilder.build();
    }

    public String ask(String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            return "Please send a non-empty message.";
        }

        try {
            // Build JSON payload for Gemini
            ObjectNode root = objectMapper.createObjectNode();
            ArrayNode contents = root.putArray("contents");

            ObjectNode user = contents.addObject();
            user.put("role", "user");
            ArrayNode userParts = user.putArray("parts");
            ObjectNode userPart0 = userParts.addObject();

            // Combine instruction + query
            String combinedText = SYSTEM_INSTRUCTION + "\n\n" + userMessage;
            userPart0.put("text", combinedText);

            // Convert to JSON object (not a string wrapper)
            String requestJson = objectMapper.writeValueAsString(root);
            String fullUrl = apiUrl + "?key=" + apiKey;

            log.debug("Sending request to Gemini: url={}, payload={}", fullUrl, requestJson);

            String responseBody = webClient.post()
                    .uri(fullUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    // Important: send as JSON string body
                    .bodyValue(requestJson)
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                            clientResponse -> clientResponse.bodyToMono(String.class)
                                    .flatMap(body -> {
                                        log.error("Gemini API returned error status: {} body: {}", clientResponse.statusCode(), body);
                                        return Mono.error(new RuntimeException("Gemini API error: " + clientResponse.statusCode() + " body: " + body));
                                    }))
                    .bodyToMono(String.class)
                    .block();

            if (responseBody == null || responseBody.isBlank()) {
                log.warn("Empty response from Gemini");
                return "Sorry, empty response from model.";
            }

            // Parse important fields robustly (same as you had)
            JsonNode rootResp = objectMapper.readTree(responseBody);

            // Primary: candidate style
            if (rootResp.has("candidates") && rootResp.get("candidates").isArray()
                    && rootResp.get("candidates").size() > 0) {

                JsonNode candidate0 = rootResp.get("candidates").get(0);
                JsonNode content = candidate0.path("content");

                if (content.isObject() && content.has("parts")) {
                    JsonNode parts = content.get("parts");
                    if (parts.isArray() && parts.size() > 0) {
                        JsonNode firstPart = parts.get(0);
                        if (firstPart.has("text") && firstPart.get("text").isTextual()) {
                            return firstPart.get("text").asText();
                        }
                    }
                }

                if (candidate0.has("output") && candidate0.get("output").isTextual()) {
                    return candidate0.get("output").asText();
                }
                if (candidate0.has("content") && candidate0.get("content").isTextual()) {
                    return candidate0.get("content").asText();
                }

                if (candidate0.has("message")) {
                    JsonNode message = candidate0.get("message");
                    JsonNode mContent = message.path("content");
                    if (mContent.isArray() && mContent.size() > 0) {
                        JsonNode p = mContent.get(0);
                        if (p.has("text")) {
                            return p.get("text").asText();
                        }
                    }
                }
            }

            // Secondary fallback
            if (rootResp.has("output") && rootResp.get("output").isTextual()) {
                return rootResp.get("output").asText();
            }

            JsonNode found = rootResp.findValue("text");
            if (found != null && found.isTextual()) {
                return found.asText();
            }

            log.warn("Could not parse Gemini response. Full response: {}", responseBody);
            return "Sorry, could not parse model response.";

        } catch (Exception ex) {
            log.error("Error calling Gemini REST API", ex);
            return "Sorry, I couldn't process that request right now.";
        }
    }
}
