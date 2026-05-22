package com.ai.interview.dto;

public class InterviewResponse {

    private String feedback;
    private int score;

    public InterviewResponse(String feedback, int score) {
        this.feedback = feedback;
        this.score = score;
    }

    public String getFeedback() {
        return feedback;
    }

    public int getScore() {
        return score;
    }
}