package com.careerpilot.ai.api;

import com.careerpilot.ai.service.AiMatchingService;
import com.careerpilot.ai.service.PublicJobPageExtractor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/api/v1")
public class ApiController {
    private final AiMatchingService matching;
    private final PublicJobPageExtractor jobExtractor;
    private final byte[] expectedToken;

    public ApiController(AiMatchingService matching, PublicJobPageExtractor jobExtractor,
                         @Value("${CAREERPILOT_APP_TOKEN:}") String token) {
        this.matching = matching;
        this.jobExtractor = jobExtractor;
        this.expectedToken = token.getBytes(StandardCharsets.UTF_8);
    }

    @GetMapping("/health")
    public Health health() { return new Health("ok", "careerpilot-ai-backend"); }

    @PostMapping("/match")
    public MatchResponse match(@RequestHeader(value = "Authorization", required = false) String authorization,
                               @Valid @RequestBody MatchRequest request) {
        authorize(authorization);
        return matching.match(request);
    }

    @PostMapping("/jobs/resolve")
    public PublicJobPageExtractor.JobDetails resolveJob(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ResolveJobRequest request) {
        authorize(authorization);
        return jobExtractor.extract(request.url());
    }

    public record ResolveJobRequest(@NotBlank @Size(max = 4096) String url) {}

    private void authorize(String authorization) {
        if (expectedToken.length < 32) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Backend app token is not configured");
        }
        String supplied = authorization != null && authorization.startsWith("Bearer ")
            ? authorization.substring(7) : "";
        if (!MessageDigest.isEqual(expectedToken, supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid application token");
        }
    }

    public record Health(String status, String service) {}
}