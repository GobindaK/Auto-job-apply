package com.careerpilot.ai.api;

import java.util.List;

public record JobResolveResponse(
    String status,
    String provider,
    String title,
    String company,
    String location,
    String description,
    String originalUrl,
    String hostedUrl,
    String applyUrlCandidate,
    String message,
    List<JobQuestion> questions
) {
    public record JobQuestion(String label, boolean required, List<JobQuestionField> fields) { }
    public record JobQuestionField(String name, String type, List<String> options) { }
}
