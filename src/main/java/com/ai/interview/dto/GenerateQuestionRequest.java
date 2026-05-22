package com.ai.interview.dto;

import jakarta.validation.constraints.NotBlank;

public class GenerateQuestionRequest {

    @NotBlank(message = "Role must not be blank")
    private String role;

    @NotBlank(message = "Difficulty must not be blank")
    private String difficulty; // easy, medium, hard

    @NotBlank(message = "Track must not be blank")
    private String track;

    private String techStack;

    // Default constructor
    public GenerateQuestionRequest() {
    }

    public GenerateQuestionRequest(String role, String difficulty, String track, String techStack) {
        this.role = role;
        this.difficulty = difficulty;
        this.track = track;
        this.techStack = techStack;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getTrack() {
        return track;
    }

    public void setTrack(String track) {
        this.track = track;
    }

    public String getTechStack() {
        return techStack;
    }

    public void setTechStack(String techStack) {
        this.techStack = techStack;
    }
}
