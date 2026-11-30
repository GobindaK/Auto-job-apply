package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class ApplicationRoutePolicyTest {
    @Test public void requiresExplicitUserVerification() {
        String url = "https://careers.example.com/jobs/123";
        assertTrue(ApplicationRoutePolicy.isSafeHttpsUrl(url));
        assertFalse(ApplicationRoutePolicy.mayUseEmployerRoute(url, false));
        assertTrue(ApplicationRoutePolicy.mayUseEmployerRoute(url, true));
    }

    @Test public void rejectsInsecureOrCredentialBearingRoutes() {
        assertFalse(ApplicationRoutePolicy.isSafeHttpsUrl("http://careers.example.com/jobs/123"));
        assertFalse(ApplicationRoutePolicy.isSafeHttpsUrl("https://user:pass@careers.example.com/jobs/123"));
        assertFalse(ApplicationRoutePolicy.isSafeHttpsUrl("https://careers.example.com:8443/jobs/123"));
    }

    @Test public void rejectsLocalAndIpAddressTargets() {
        assertFalse(ApplicationRoutePolicy.isSafeHttpsUrl("https://localhost/apply"));
        assertFalse(ApplicationRoutePolicy.isSafeHttpsUrl("https://127.0.0.1/apply"));
        assertFalse(ApplicationRoutePolicy.isSafeHttpsUrl("https://jobs.internal/apply"));
        assertFalse(ApplicationRoutePolicy.isSafeHttpsUrl("https://intranet/apply"));
    }

    @Test public void acceptsNormalPublicHttpsDomains() {
        assertTrue(ApplicationRoutePolicy.isSafeHttpsUrl("https://jobs.lever.co/acme/123"));
        assertTrue(ApplicationRoutePolicy.isSafeHttpsUrl("https://acme.wd5.myworkdayjobs.com/careers"));
    }


    @Test public void acceptsPublicHttpsBackendOriginsAndPathPrefixes() {
        assertTrue(ApplicationRoutePolicy.isSafeBackendBaseUrl("https://api.careerpilot.example.com"));
        assertTrue(ApplicationRoutePolicy.isSafeBackendBaseUrl("https://api.example.com/careerpilot"));
    }

    @Test public void rejectsBackendUrlsWithQueryFragmentsOrPathTraversal() {
        assertFalse(ApplicationRoutePolicy.isSafeBackendBaseUrl("https://api.example.com?tenant=one"));
        assertFalse(ApplicationRoutePolicy.isSafeBackendBaseUrl("https://api.example.com#fragment"));
        assertFalse(ApplicationRoutePolicy.isSafeBackendBaseUrl("https://api.example.com/../other"));
        assertFalse(ApplicationRoutePolicy.isSafeBackendBaseUrl("https://api.example.com/%2e%2e%2fother"));
        assertFalse(ApplicationRoutePolicy.isSafeBackendBaseUrl("https://api.example.com/%5c..%5cother"));
        assertFalse(ApplicationRoutePolicy.isSafeBackendBaseUrl("http://api.example.com"));
        assertFalse(ApplicationRoutePolicy.isSafeBackendBaseUrl("https://user:pass@api.example.com"));
    }

    @Test public void normalizesBackendTrailingSlashes() {
        assertEquals("https://api.example.com/careerpilot",
            ApplicationRoutePolicy.normalizeBackendBaseUrl("  https://api.example.com/careerpilot///  "));
        assertEquals("", ApplicationRoutePolicy.normalizeBackendBaseUrl(null));
    }
}
