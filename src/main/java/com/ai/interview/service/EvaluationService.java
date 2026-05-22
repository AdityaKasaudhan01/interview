package com.ai.interview.service;

import com.ai.interview.model.InterviewResult;
import com.ai.interview.repository.InterviewResultRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class EvaluationService {

    @Autowired
    private InterviewResultRepository repository;

    @Autowired
    private GeminiService geminiService;

    /**
     * Evaluate a single answer.
     * The authenticated username is used to tie the result to the current user.
     */
    public InterviewResult evaluate(String question, String answer) {
        String username = currentUsername();
        validateInputs(question, answer);

        log.info("[EvaluationService] evaluate — user={} questionLen={} answerLen={}",
                username, question != null ? question.length() : 0, answer != null ? answer.length() : 0);

        String aiResponse;
        long startMs = System.currentTimeMillis();
        try {
            String prompt = buildPrompt(question, answer);
            aiResponse = geminiService.getAIResponse(prompt);
        } catch (RuntimeException e) {
            log.error("[EvaluationService] Gemini call failed for user={}: {}", username, e.getMessage());
            throw new RuntimeException("Evaluation failed while generating AI feedback: " + e.getMessage(), e);
        }
        long durationMs = System.currentTimeMillis() - startMs;
        log.info("[EvaluationService] Gemini response received — user={} durationMs={} responseLen={}",
                username, durationMs, aiResponse != null ? aiResponse.length() : 0);

        int score         = extractInt(aiResponse, "SCORE:");
        String feedback   = extractField(aiResponse, "FEEDBACK:", "STRENGTHS:");
        String strengths  = extractField(aiResponse, "STRENGTHS:", "WEAKNESSES:");
        String weaknesses = extractField(aiResponse, "WEAKNESSES:", "SUGGESTED_ANSWER:");
        String suggested  = extractField(aiResponse, "SUGGESTED_ANSWER:", null);

        log.info("[EvaluationService] Parsed — user={} score={}", username, score);

        InterviewResult result = new InterviewResult();
        result.setUsername(username);
        result.setQuestion(question);
        result.setAnswer(answer);
        result.setScore(score);
        result.setFeedback(feedback);
        result.setStrengths(strengths);
        result.setWeaknesses(weaknesses);
        result.setSuggestedAnswer(suggested);

        InterviewResult saved = repository.save(result);
        log.info("[EvaluationService] Saved — user={} resultId={} score={}", username, saved.getId(), score);
        return saved;
    }

    /**
     * Retrieve a result by its ID, scoped to the current user only.
     * Prevents a user from reading another user's report by guessing IDs.
     */
    public InterviewResult getById(Long id) {
        String username = currentUsername();
        return repository.findByIdAndUsername(id, username)
                .orElseThrow(() -> new RuntimeException("Result not found or not accessible: " + id));
    }

    /**
     * Return all evaluation results for the authenticated user, newest first.
     */
    public List<InterviewResult> getMyResults() {
        String username = currentUsername();
        return repository.findByUsernameOrderByIdDesc(username);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getPrincipal() instanceof String)
                ? (String) auth.getPrincipal() : "anonymous";
    }

    private void validateInputs(String question, String answer) {
        if (question == null || question.isBlank())
            throw new IllegalArgumentException("Question must not be blank");
        if (answer == null || answer.isBlank())
            throw new IllegalArgumentException("Answer must not be blank");
    }

    private String buildPrompt(String question, String answer) {
        return """
                You are an expert technical interviewer. Evaluate the following interview answer fairly and strictly.

                Question: %s

                Candidate Answer: %s

                Respond in EXACTLY the following format — copy each label exactly, then write directly after it:

                SCORE: <integer 1–10>
                FEEDBACK: <2–3 sentences covering correctness, clarity, and completeness>
                STRENGTHS: <bullet points of what was done well — 1–3 items separated by newlines>
                WEAKNESSES: <bullet points of what was missing or incorrect — 1–3 items separated by newlines>
                SUGGESTED_ANSWER: <a detailed, production-quality model answer>

                Rules:
                - Grade technical accuracy and depth. Do not reward effort.
                - Score 9–10 = production-grade; 7–8 = conceptually correct but shallow;
                  4–6 = partially correct; 1–3 = fundamentally wrong.
                - Do not include extra labels or sections beyond those listed above.
                """.formatted(question, answer);
    }

    private int extractInt(String text, String label) {
        try {
            int start = text.indexOf(label);
            if (start == -1) return 5;
            start += label.length();
            int end = text.indexOf("\n", start);
            String numStr = (end == -1 ? text.substring(start) : text.substring(start, end)).trim();
            return Integer.parseInt(numStr);
        } catch (Exception e) {
            log.warn("[EvaluationService] extractInt failed for label={} text={}", label, text, e);
            return 5;
        }
    }

    private String extractField(String text, String startLabel, String endLabel) {
        try {
            int start = text.indexOf(startLabel);
            if (start == -1) return "";
            start += startLabel.length();
            int end = endLabel != null ? text.indexOf(endLabel, start) : -1;
            return (end == -1 ? text.substring(start) : text.substring(start, end)).trim();
        } catch (Exception e) {
            log.warn("[EvaluationService] extractField failed for label={}", startLabel, e);
            return "";
        }
    }
}
