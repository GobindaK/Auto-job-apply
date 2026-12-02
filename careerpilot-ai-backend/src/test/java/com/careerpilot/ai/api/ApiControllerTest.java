package com.careerpilot.ai.api;

import com.careerpilot.ai.service.AiMatchingService;
import com.careerpilot.ai.service.PublicAtsJobResolver;
import com.careerpilot.ai.service.ScreenshotOcrService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiControllerTest {
    private static final String TOKEN = "careerpilot-test-token-123456789012345";
    private static final String URL = "https://boards.greenhouse.io/acme/jobs/123";

    @Test
    void resolveRequiresValidCareerPilotToken() {
        PublicAtsJobResolver resolver = mock(PublicAtsJobResolver.class);
        ApiController controller = new ApiController(mock(AiMatchingService.class), resolver, mock(ScreenshotOcrService.class), TOKEN);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.resolveJob("Bearer wrong-token", new JobResolveRequest(URL)));
        assertEquals(401, error.getStatusCode().value());
        verifyNoInteractions(resolver);
    }

    @Test
    void resolveCallsOnlyThePublicAtsResolverAfterAuthorization() {
        PublicAtsJobResolver resolver = mock(PublicAtsJobResolver.class);
        JobResolveResponse expected = new JobResolveResponse("complete", "GREENHOUSE",
            "Network Engineer", "Acme", "Bengaluru", "Linux and TCP/IP",
            URL, URL, "", "Public job details retrieved.", List.of());
        when(resolver.resolve(URL)).thenReturn(expected);
        ApiController controller = new ApiController(mock(AiMatchingService.class), resolver, mock(ScreenshotOcrService.class), TOKEN);

        JobResolveResponse actual = controller.resolveJob("Bearer " + TOKEN, new JobResolveRequest(URL));
        assertSame(expected, actual);
        verify(resolver).resolve(URL);
    }


    @Test
    void screenshotOcrRequiresValidCareerPilotToken() {
        ScreenshotOcrService ocr = mock(ScreenshotOcrService.class);
        ApiController controller = new ApiController(mock(AiMatchingService.class),
            mock(PublicAtsJobResolver.class), ocr, TOKEN);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.ocrJobScreenshots("Bearer wrong-token", List.of()));
        assertEquals(401, error.getStatusCode().value());
        verifyNoInteractions(ocr);
    }

    @Test
    void shortServerTokenFailsClosed() {
        ApiController controller = new ApiController(mock(AiMatchingService.class),
            mock(PublicAtsJobResolver.class), mock(ScreenshotOcrService.class), "short");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.resolveJob("Bearer short", new JobResolveRequest(URL)));
        assertEquals(503, error.getStatusCode().value());
    }
}
