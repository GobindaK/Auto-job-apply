package com.careerpilot.ai.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record JobResolveRequest(
    @NotBlank @Size(max = 2048) String url
) { }
