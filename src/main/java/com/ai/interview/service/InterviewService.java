package com.ai.interview.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class InterviewService {

    @Value("${gemini.model-name:gemini-1.5-flash}")
    private String modelName;

    private final GeminiService geminiService;

    public InterviewService(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    public String generateQuestion(
            String role, String difficulty, String track, String techStack) {

        String prompt = buildPrompt(role, difficulty, track, techStack);
        log.info("[InterviewService] Generating question — role={} difficulty={} track={} techStack={}",
                role, difficulty, track, techStack);

        String raw = geminiService.getAIResponse(prompt);

        String question = raw.trim();
        log.info("[InterviewService] Question generated ({} chars)", question.length());
        return question;
    }

    private String buildPrompt(String role, String difficulty, String track, String techStack) {
        String guard;
        switch (difficulty.toLowerCase()) {
            case "easy" -> guard = """
                    - Question must be ONE sentence. Test fundamental understanding only.
                    """;
            case "hard" -> guard = """
                    - Question must be FIVE sentences or multiple sub-parts covering
                      system design, architecture trade-offs, or deep reasoning.
                    """;
            default -> guard = """
                    - Question must be 2–5 sentences. Scenario-based or short coding problem.
                    """;
        }

        return """
                You are a senior technical interviewer at a top-tier technology company.

                Role    : %s
                Track   : %s
                Tech    : %s
                Level   : %s

                Task:
                Generate EXACTLY ONE sharp, focused interview question. Nothing else — no preamble, no numbering.

                %s
                Rules:
                - If tech stack is provided, the question must touch at least one listed technology.
                - Do not include answers, explanations, or follow-ups.
                """.formatted(role, track, techStack, difficulty, guard);
    }
}
