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
}
