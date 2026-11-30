package com.careerpilot.ai.api;

import com.careerpilot.ai.service.AiMatchingService;
import com.careerpilot.ai.service.PublicJobPageExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiControllerTest {
    private static final String TOKEN = "careerpilot-test-token-0123456789-abcdef";

    @Test
    void resolverRequiresTheConfiguredBearerToken() {
        PublicJobPageExtractor extractor = mock(PublicJobPageExtractor.class);
        ApiController controller = new ApiController(mock(AiMatchingService.class),extractor,TOKEN);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.resolveJob("Bearer wrong-token",new ApiController.ResolveJobRequest("https://www.linkedin.com/jobs/view/123")));
        assertEquals(HttpStatus.UNAUTHORIZED,error.getStatusCode());
        verifyNoInteractions(extractor);
    }

    @Test
    void resolverDelegatesOnlyAfterAuthorization() {
        PublicJobPageExtractor extractor = mock(PublicJobPageExtractor.class);
        ApiController controller = new ApiController(mock(AiMatchingService.class),extractor,TOKEN);
        String url = "https://www.linkedin.com/jobs/view/123";
        PublicJobPageExtractor.JobDetails expected = new PublicJobPageExtractor.JobDetails(
            "Network Engineer","Example Networks","Bengaluru","Public job description long enough for a preview.",
            "LinkedIn","partial","Review the listing.");
        when(extractor.extract(url)).thenReturn(expected);

        PublicJobPageExtractor.JobDetails actual = controller.resolveJob("Bearer "+TOKEN,
            new ApiController.ResolveJobRequest(url));

        assertSame(expected,actual);
        verify(extractor).extract(url);
    }

    @Test
    void resolverFailsClosedWhenServerTokenIsNotConfigured() {
        PublicJobPageExtractor extractor = mock(PublicJobPageExtractor.class);
        ApiController controller = new ApiController(mock(AiMatchingService.class),extractor,"");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.resolveJob("Bearer "+TOKEN,new ApiController.ResolveJobRequest("https://www.linkedin.com/jobs/view/123")));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,error.getStatusCode());
        verifyNoInteractions(extractor);
    }
}
