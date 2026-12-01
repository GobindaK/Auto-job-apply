package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class ProfileInputPolicyTest {
    @Test public void optionalContactFieldsMayRemainBlank() {
        assertTrue(ProfileInputPolicy.isOptionalEmailValid(""));
        assertTrue(ProfileInputPolicy.isOptionalEmailValid("   "));
        assertTrue(ProfileInputPolicy.isOptionalPhoneValid(null));
    }

    @Test public void acceptsCommonEmailAddresses() {
        assertTrue(ProfileInputPolicy.isOptionalEmailValid("student@example.com"));
        assertTrue(ProfileInputPolicy.isOptionalEmailValid("first.last+jobs@example.co.in"));
    }

    @Test public void rejectsMalformedEmailAddresses() {
        assertFalse(ProfileInputPolicy.isOptionalEmailValid("student"));
        assertFalse(ProfileInputPolicy.isOptionalEmailValid("student@"));
        assertFalse(ProfileInputPolicy.isOptionalEmailValid("@example.com"));
        assertFalse(ProfileInputPolicy.isOptionalEmailValid("student..name@example.com"));
        assertFalse(ProfileInputPolicy.isOptionalEmailValid("student@example"));
    }

    @Test public void acceptsInternationalPhoneFormatting() {
        assertTrue(ProfileInputPolicy.isOptionalPhoneValid("+91 90000 00000"));
        assertTrue(ProfileInputPolicy.isOptionalPhoneValid("(415) 555-0132"));
        assertTrue(ProfileInputPolicy.isOptionalPhoneValid("9000000000"));
    }

    @Test public void rejectsInvalidPhoneCharactersAndLengths() {
        assertFalse(ProfileInputPolicy.isOptionalPhoneValid("12345"));
        assertFalse(ProfileInputPolicy.isOptionalPhoneValid("call-me-please"));
        assertFalse(ProfileInputPolicy.isOptionalPhoneValid("+91+9000000000"));
        assertFalse(ProfileInputPolicy.isOptionalPhoneValid("1234567890123456"));
    }

    @Test public void acceptsNonNegativeExperienceAndSalaryDecimals() {
        assertTrue(ProfileInputPolicy.isOptionalNonNegativeDecimal("3.5"));
        assertTrue(ProfileInputPolicy.isOptionalNonNegativeDecimal("14"));
        assertTrue(ProfileInputPolicy.isOptionalNonNegativeDecimal("0.00"));
        assertTrue(ProfileInputPolicy.isOptionalNonNegativeDecimal(""));
    }

    @Test public void rejectsNegativeMalformedAndOverPreciseDecimals() {
        assertFalse(ProfileInputPolicy.isOptionalNonNegativeDecimal("-1"));
        assertFalse(ProfileInputPolicy.isOptionalNonNegativeDecimal("3.555"));
        assertFalse(ProfileInputPolicy.isOptionalNonNegativeDecimal("1,200"));
        assertFalse(ProfileInputPolicy.isOptionalNonNegativeDecimal("1e3"));
    }

    @Test public void trimsOuterWhitespaceAndRejectsInvalidDomainLabels() {
        assertTrue(ProfileInputPolicy.isOptionalEmailValid(" student@example.com "));
        assertFalse(ProfileInputPolicy.isOptionalEmailValid("student@-example.com"));
        assertFalse(ProfileInputPolicy.isOptionalEmailValid("student@example-.com"));
    }

    @Test public void rejectsPunctuationOnlyPhoneAndMisplacedPlus() {
        assertFalse(ProfileInputPolicy.isOptionalPhoneValid("()-"));
        assertFalse(ProfileInputPolicy.isOptionalPhoneValid("91+9000000000"));
    }

    @Test public void decimalFieldsRequireDigitsAndAtMostTwoFractionalPlaces() {
        assertTrue(ProfileInputPolicy.isOptionalNonNegativeDecimal("0.01"));
        assertFalse(ProfileInputPolicy.isOptionalNonNegativeDecimal(".5"));
        assertFalse(ProfileInputPolicy.isOptionalNonNegativeDecimal("5."));
    }

    @Test public void noticePeriodMustBeAWholeNonNegativeNumber() {
        assertTrue(ProfileInputPolicy.isOptionalNonNegativeInteger("60"));
        assertTrue(ProfileInputPolicy.isOptionalNonNegativeInteger("0"));
        assertTrue(ProfileInputPolicy.isOptionalNonNegativeInteger(""));
        assertFalse(ProfileInputPolicy.isOptionalNonNegativeInteger("-30"));
        assertFalse(ProfileInputPolicy.isOptionalNonNegativeInteger("30.5"));
    }
}
