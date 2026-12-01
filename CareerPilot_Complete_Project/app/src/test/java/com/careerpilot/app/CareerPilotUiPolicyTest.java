package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class CareerPilotUiPolicyTest {
    @Test
    public void successUsesGreenSurface() {
        assertEquals(0xffeaf7ef, CareerPilotUiPolicy.statusSurfaceFor(0xff18794e));
    }

    @Test
    public void warningUsesAmberSurface() {
        assertEquals(0xfffff7e8, CareerPilotUiPolicy.statusSurfaceFor(0xffb45309));
    }

    @Test
    public void errorUsesRedSurface() {
        assertEquals(0xfffff1f0, CareerPilotUiPolicy.statusSurfaceFor(0xffb42318));
    }

    @Test
    public void neutralUsesSlateSurface() {
        assertEquals(0xfff1f5f9, CareerPilotUiPolicy.statusSurfaceFor(0xff64748b));
    }

    @Test
    public void unknownStatusDefaultsToInformationalSurface() {
        assertEquals(0xffeaf0ff, CareerPilotUiPolicy.statusSurfaceFor(0xff3157d5));
    }

    @Test
    public void primaryAndSecondaryActionsHaveDistinctRippleFeedback() {
        assertEquals(0x33ffffff, CareerPilotUiPolicy.rippleColorFor(true));
        assertEquals(0x223157d5, CareerPilotUiPolicy.rippleColorFor(false));
    }
}
