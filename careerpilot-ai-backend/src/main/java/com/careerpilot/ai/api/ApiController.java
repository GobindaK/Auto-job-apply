package com.careerpilot.ai.api;

import com.careerpilot.ai.service.AiMatchingService;
import com.careerpilot.ai.service.PublicAtsJobResolver;
import com.careerpilot.ai.service.ScreenshotOcrService;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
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
    private final PublicAtsJobResolver jobResolver;
    private final ScreenshotOcrService screenshotOcr;
    private final byte[] expectedToken;

    public ApiController(AiMatchingService matching, PublicAtsJobResolver jobResolver,
                         ScreenshotOcrService screenshotOcr, @Value("${CAREERPILOT_APP_TOKEN:}") String token) {
        this.matching = matching;
        this.jobResolver = jobResolver;
        this.screenshotOcr = screenshotOcr;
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

    /**
     * Resolves only published Greenhouse/Lever/Ashby/SmartRecruiters job URLs through their documented public APIs.
     * No resume, profile data, cookies or third-party credentials are sent to those providers.
     */
    @PostMapping("/jobs/resolve")
    public JobResolveResponse resolveJob(@RequestHeader(value = "Authorization", required = false) String authorization,
                                         @Valid @RequestBody JobResolveRequest request) {
        authorize(authorization);
        return jobResolver.resolve(request.url());
    }

    /** OCRs explicitly selected job screenshots in temporary server files; images are deleted after processing. */
    @PostMapping(value = "/jobs/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ScreenshotOcrService.Result ocrJobScreenshots(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam("screenshots") List<MultipartFile> screenshots) {
        authorize(authorization);
        return screenshotOcr.recognize(screenshots);
    }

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