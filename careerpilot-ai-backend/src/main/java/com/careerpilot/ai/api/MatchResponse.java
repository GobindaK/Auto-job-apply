package com.careerpilot.ai.api;

import java.util.List;

public record MatchResponse(
    int score,
    boolean recommended,
    String summary,
    List<String> matchedSkills,
    List<String> missingSkills,
    List<String> reasons,
    List<String> resumeImprovements
) {}