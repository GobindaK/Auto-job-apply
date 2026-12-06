package com.careerpilot.ai.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MatchRequest(
    @NotBlank @Size(max = 12000) String resumeText,
    @NotBlank @Size(max = 300) String targetRole,
    @Size(max = 120) String preferredLocation,
    @Size(max = 80) String experience,
    @Size(max = 80) String expectedSalary,
    @NotBlank @Size(max = 250) String jobTitle,
    @Size(max = 250) String company,
    @Size(max = 120) String jobLocation,
    @NotBlank @Size(max = 16000) String jobDescription,
    @Size(max = 3000) String targetSkills
) {
    /** Backward-compatible constructor for existing clients and tests. */
    public MatchRequest(String resumeText, String targetRole, String preferredLocation,
                        String experience, String expectedSalary, String jobTitle,
                        String company, String jobLocation, String jobDescription) {
        this(resumeText, targetRole, preferredLocation, experience, expectedSalary,
            jobTitle, company, jobLocation, jobDescription, "");
    }
}
