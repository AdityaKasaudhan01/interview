package com.ai.interview.controller;

import com.ai.interview.config.RateLimited;
import com.ai.interview.dto.QuestionRequest;
import com.ai.interview.dto.GenerateQuestionRequest;
import com.ai.interview.model.InterviewResult;
import com.ai.interview.service.EvaluationService;
import com.ai.interview.service.InterviewService;
import com.ai.interview.service.PdfService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/interview")
@CrossOrigin
public class InterviewController {

    @Autowired
    private EvaluationService evaluationService;

    @Autowired
    private InterviewService interviewService;

    @Autowired
    private PdfService pdfService;

    // TEST API
    @GetMapping("/test")
    public String test() {
        return "API is working 🚀";
    }

    // GENERATE API (JSON)
    @RateLimited
    @PostMapping("/generate")
    public Map<String, String> generate(@Valid @RequestBody GenerateQuestionRequest request) {
        String question = interviewService.generateQuestion(
                request.getRole(),
                request.getDifficulty(),
                request.getTrack(),
                request.getTechStack()
        );
        return Map.of("question", question);
    }

    // EVALUATE API (JSON) — @Valid triggers GlobalExceptionHandler on bad input
    @RateLimited
    @PostMapping("/evaluate")
    public InterviewResult evaluate(@Valid @RequestBody QuestionRequest request) {
        return evaluationService.evaluate(
                request.getQuestion(),
                request.getAnswer()
        );
    }

    // DOWNLOAD PDF REPORT
    @GetMapping("/report/{id}")
    public ResponseEntity<byte[]> downloadReport(@PathVariable Long id) {

        InterviewResult result = evaluationService.getById(id);

        byte[] pdf = pdfService.generatePdf(result);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
