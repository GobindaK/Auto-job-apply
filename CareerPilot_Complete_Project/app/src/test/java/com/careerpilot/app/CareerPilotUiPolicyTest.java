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

    @Test
    public void defaultFontScaleKeepsSingleRowNavigation() {
        assertEquals(false, CareerPilotUiPolicy.usesExpandedNavigation(1.0f));
        assertEquals(false, CareerPilotUiPolicy.usesExpandedNavigation(1.29f));
    }

    @Test
    public void largeFontScaleUsesTwoRowsWithoutRemovingTabs() {
        assertEquals(true, CareerPilotUiPolicy.usesExpandedNavigation(1.3f));
        assertEquals(true, CareerPilotUiPolicy.usesExpandedNavigation(2.0f));
    }

    @Test
    public void searchActionsStackForLargeFontsWithoutChangingNormalLayout() {
        assertEquals(false, CareerPilotUiPolicy.usesStackedSearchActions(1.0f));
        assertEquals(false, CareerPilotUiPolicy.usesStackedSearchActions(1.29f));
        assertEquals(true, CareerPilotUiPolicy.usesStackedSearchActions(1.3f));
        assertEquals(true, CareerPilotUiPolicy.usesStackedSearchActions(2.0f));
        assertEquals(false, CareerPilotUiPolicy.usesStackedSearchActions(Float.NaN));
    }

    @Test
    public void phoneWidthUsesTwoMetricColumnsAtNormalTextScale() {
        assertEquals(2, CareerPilotUiPolicy.applicationMetricColumns(1.0f, 360));
        assertEquals(2, CareerPilotUiPolicy.applicationMetricColumns(1.0f, 430));
        assertEquals(2, CareerPilotUiPolicy.applicationMetricColumns(1.29f, 559));
    }

    @Test
    public void wideWindowUsesThreeMetricColumnsAtNormalTextScale() {
        assertEquals(3, CareerPilotUiPolicy.applicationMetricColumns(1.0f, 560));
        assertEquals(3, CareerPilotUiPolicy.applicationMetricColumns(1.0f, 720));
    }

    @Test
    public void largeTextUsesTwoMetricColumnsEvenOnWideWindow() {
        assertEquals(2, CareerPilotUiPolicy.applicationMetricColumns(1.3f, 720));
        assertEquals(2, CareerPilotUiPolicy.applicationMetricColumns(2.0f, 900));
    }

    @Test
    public void invalidFontScaleUsesWidthAndFallsBackSafely() {
        assertEquals(2, CareerPilotUiPolicy.applicationMetricColumns(Float.NaN, 400));
        assertEquals(3, CareerPilotUiPolicy.applicationMetricColumns(Float.POSITIVE_INFINITY, 600));
    }

    @Test
    public void firstPageHeadingHasCompactTopSpacingAndSectionsKeepHierarchy() {
        assertEquals(8, CareerPilotUiPolicy.sectionHeadingTopSpacingDp(true));
        assertEquals(18, CareerPilotUiPolicy.sectionHeadingTopSpacingDp(false));
    }

    @Test
    public void expandedNavigationRowHeightGrowsForLargeFonts() {
        assertEquals(56, CareerPilotUiPolicy.navigationRowHeightDp(1.3f));
        assertEquals(72, CareerPilotUiPolicy.navigationRowHeightDp(2.0f));
        assertEquals(102, CareerPilotUiPolicy.navigationRowHeightDp(3.0f));
    }

    @Test
    public void invalidFontScaleFallsBackToSafeNavigationHeight() {
        assertEquals(false, CareerPilotUiPolicy.usesExpandedNavigation(Float.NaN));
        assertEquals(56, CareerPilotUiPolicy.navigationRowHeightDp(Float.NaN));
        assertEquals(56, CareerPilotUiPolicy.navigationRowHeightDp(Float.POSITIVE_INFINITY));
    }
    @Test
    public void metricAccessibilityLabelCombinesCaptionAndValue() {
        assertEquals("Applied today: 3 / 20",
            CareerPilotUiPolicy.applicationMetricAccessibilityLabel("Applied today", "3 / 20"));
    }

    @Test
    public void metricAccessibilityLabelNormalizesWhitespace() {
        assertEquals("Interview count: 4",
            CareerPilotUiPolicy.applicationMetricAccessibilityLabel("  Interview count ", "  4  "));
    }

    @Test
    public void metricAccessibilityLabelHasFallbacksForMissingValues() {
        assertEquals("Application metric: Not available",
            CareerPilotUiPolicy.applicationMetricAccessibilityLabel(null, null));
        assertEquals("Offers: Not available",
            CareerPilotUiPolicy.applicationMetricAccessibilityLabel("Offers", "  "));
    }

    @Test
    public void metricAccessibilityLabelCollapsesAsciiAndUnicodeWhitespace() {
        assertEquals("Applied today: 3 / 20",
            CareerPilotUiPolicy.applicationMetricAccessibilityLabel(
                "Applied\t\ntoday", "3\u00a0  / 20"));
    }

    @Test
    public void metricAccessibilityLabelDoesNotAddLeadingOrTrailingSpaces() {
        assertEquals("Interview count: 4",
            CareerPilotUiPolicy.applicationMetricAccessibilityLabel(
                "\u2003 Interview count \u00a0", "\t4\n"));
    }

    @Test
    public void jobCardGuttersAdaptToWindowWidth() {
        assertEquals(14, CareerPilotUiPolicy.jobCardHorizontalPaddingDp(320));
        assertEquals(16, CareerPilotUiPolicy.jobCardHorizontalPaddingDp(400));
        assertEquals(20, CareerPilotUiPolicy.jobCardHorizontalPaddingDp(700));
        assertEquals(24, CareerPilotUiPolicy.jobCardHorizontalPaddingDp(900));
    }

    @Test
    public void jobCardGuttersHandleBreakpointBoundaries() {
        assertEquals(14, CareerPilotUiPolicy.jobCardHorizontalPaddingDp(359));
        assertEquals(16, CareerPilotUiPolicy.jobCardHorizontalPaddingDp(360));
        assertEquals(20, CareerPilotUiPolicy.jobCardHorizontalPaddingDp(600));
        assertEquals(24, CareerPilotUiPolicy.jobCardHorizontalPaddingDp(840));
    }

    @Test
    public void pageGuttersAdaptFromCompactPhonesToWideWindows() {
        assertEquals(14, CareerPilotUiPolicy.pageHorizontalPaddingDp(320));
        assertEquals(18, CareerPilotUiPolicy.pageHorizontalPaddingDp(400));
        assertEquals(24, CareerPilotUiPolicy.pageHorizontalPaddingDp(700));
        assertEquals(28, CareerPilotUiPolicy.pageHorizontalPaddingDp(900));
    }

    @Test
    public void largeWindowsUseCenteredReadableContentWidth() {
        assertEquals(-1, CareerPilotUiPolicy.maxContentWidthDp(320));
        assertEquals(-1, CareerPilotUiPolicy.maxContentWidthDp(840));
        assertEquals(840, CareerPilotUiPolicy.maxContentWidthDp(1000));
        assertEquals(840, CareerPilotUiPolicy.maxContentWidthDp(1200));
    }

    @Test
    public void largeAccessibilityTextUsesNarrowerTabletReadingColumn() {
        assertEquals(720, CareerPilotUiPolicy.maxContentWidthDp(1000, 1.3f));
        assertEquals(720, CareerPilotUiPolicy.maxContentWidthDp(1200, 2.0f));
        assertEquals(840, CareerPilotUiPolicy.maxContentWidthDp(1200, 1.29f));
        assertEquals(-1, CareerPilotUiPolicy.maxContentWidthDp(800, 2.0f));
    }

    @Test
    public void invalidFontScaleKeepsDefaultWideContentWidth() {
        assertEquals(840, CareerPilotUiPolicy.maxContentWidthDp(1000, Float.NaN));
        assertEquals(840, CareerPilotUiPolicy.maxContentWidthDp(1000, Float.POSITIVE_INFINITY));
    }

    @Test
    public void compactPhonesStackJobCardActionsWithoutChangingNavigationPolicy() {
        assertEquals(true, CareerPilotUiPolicy.usesStackedJobActions(1.0f, 320));
        assertEquals(true, CareerPilotUiPolicy.usesStackedJobActions(1.0f, 359));
        assertEquals(false, CareerPilotUiPolicy.usesStackedJobActions(1.0f, 360));
        assertEquals(false, CareerPilotUiPolicy.usesStackedJobActions(1.0f, 430));
        assertEquals(true, CareerPilotUiPolicy.usesStackedJobActions(1.3f, 430));
        assertEquals(true, CareerPilotUiPolicy.usesStackedJobActions(Float.NaN, 320));
    }

}
