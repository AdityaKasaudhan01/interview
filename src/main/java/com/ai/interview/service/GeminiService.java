package com.ai.interview.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import lombok.extern.slf4j.Slf4j;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.model-name:gemini-1.5-flash}")
    private String modelName;

    @Value("${gemini.connect-timeout-ms:10000}")
    private int connectTimeoutMs;

    @Value("${gemini.read-timeout-ms:30000}")
    private int readTimeoutMs;

    private final WebClient webClient;

    public GeminiService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
    }

    public String getAIResponse(String prompt) {
        log.debug("[GeminiService] Sending prompt — model={}", modelName);

        Map<String, Object> text  = Map.of("text", prompt);
        Map<String, Object> part  = Map.of("role", "user", "parts", List.of(text));
        Map<String, Object> body  = Map.of("contents", List.of(part));

        String url = String.format("/v1/models/%s:generateContent?key=%s", modelName, apiKey);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = webClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .doOnNext(bodyMap -> log.debug("[GeminiService] Received raw response: {}", bodyMap))
                    .retryWhen(Retry.backoff(2, java.time.Duration.ofSeconds(2))
                            .filter(this::isRetryableStatus)
                            .onRetryExhaustedThrow((spec, signal) ->
                                    new RuntimeException(
                                            "Gemini API retry exhausted after 2 attempts: " + signal.failure().getMessage(),
                                            signal.failure())))
                    .block(Duration.ofMillis(readTimeoutMs));

            return extractText(response);

        } catch (WebClientResponseException e) {
            String bodyStr = e.getResponseBodyAsString();
            log.error("[GeminiService] Gemini HTTP error status={} body={}", e.getStatusCode(), bodyStr);
            String customMsg = null;
            try {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                Map<?, ?> errorMap = mapper.readValue(bodyStr, Map.class);
                if (errorMap != null && errorMap.containsKey("error")) {
                    Object errorObj = errorMap.get("error");
                    if (errorObj instanceof Map) {
                        Map<?, ?> innerMap = (Map<?, ?>) errorObj;
                        customMsg = String.valueOf(innerMap.get("message"));
                    }
                }
            } catch (Exception ex) {
                log.debug("[GeminiService] Failed to parse HTTP error response body as JSON: {}", ex.getMessage());
            }
            String message = (customMsg != null) ? customMsg : e.getMessage();
            throw new RuntimeException("Gemini API error: " + message, e);
        } catch (WebClientRequestException e) {
            log.error("[GeminiService] Gemini connection error: {}", e.getMessage());
            throw new RuntimeException("Gemini API connection error: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("[GeminiService] Unexpected Gemini error: {}", e.getMessage(), e);
            throw new RuntimeException("Gemini error: " + e.getMessage(), e);
        }
    }

    private boolean isRetryableStatus(Throwable t) {
        if (t instanceof WebClientResponseException e) {
            int status = e.getStatusCode().value();
            log.warn("[GeminiService] Transient-safe HTTP status — retrying: status={}", status);
            return status == 429 || status == 500 || status == 502 || status == 503;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> body) {
        if (body == null) {
            throw new RuntimeException("Gemini API returned an empty response body");
        }

        // Handle error responses directly (e.g. invalid API key or bad parameters)
        if (body.containsKey("error")) {
            Object errorObj = body.get("error");
            if (errorObj instanceof Map) {
                Map<String, Object> errorMap = (Map<String, Object>) errorObj;
                String message = String.valueOf(errorMap.get("message"));
                throw new RuntimeException("Gemini API error: " + message);
            }
            throw new RuntimeException("Gemini API error: " + errorObj);
        }

        Object candidatesObj = body.get("candidates");
        if (candidatesObj == null) {
            throw new RuntimeException("Gemini API error (no candidates): " + body);
        }

        if (!(candidatesObj instanceof List)) {
            throw new RuntimeException("Gemini API structure error: candidates is not a list. Received: " + candidatesObj);
        }

        List<?> candidates = (List<?>) candidatesObj;
        if (candidates.isEmpty()) {
            throw new RuntimeException("Gemini API error: candidates list is empty");
        }

        Object firstCandidateObj = candidates.get(0);
        if (!(firstCandidateObj instanceof Map)) {
            throw new RuntimeException("Gemini API structure error: first candidate is not a map. Received: " + firstCandidateObj);
        }

        Map<?, ?> firstCandidate = (Map<?, ?>) firstCandidateObj;
        Object contentObj = firstCandidate.get("content");
        if (contentObj == null) {
            throw new RuntimeException("Gemini API error: content is null in first candidate");
        }

        if (!(contentObj instanceof Map)) {
            throw new RuntimeException("Gemini API structure error: content is not a map. Received: " + contentObj);
        }

        Map<?, ?> content = (Map<?, ?>) contentObj;
        Object partsObj = content.get("parts");
        if (partsObj == null) {
            throw new RuntimeException("Gemini API error: parts list is null in content");
        }

        if (!(partsObj instanceof List)) {
            throw new RuntimeException("Gemini API structure error: parts is not a list. Received: " + partsObj);
        }

        List<?> parts = (List<?>) partsObj;
        if (parts.isEmpty()) {
            throw new RuntimeException("Gemini API error: parts list is empty");
        }

        Object firstPartObj = parts.get(0);
        if (!(firstPartObj instanceof Map)) {
            throw new RuntimeException("Gemini API structure error: first part is not a map. Received: " + firstPartObj);
        }

        Map<?, ?> firstPart = (Map<?, ?>) firstPartObj;
        Object textObj = firstPart.get("text");
        if (textObj == null) {
            throw new RuntimeException("Gemini API error: text field is null in first part");
        }

        log.debug("[GeminiService] Extracted text length={}", textObj.toString().length());
        return textObj.toString();
    }
}
