package edu.example.campus.rules;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InputRulesTest {
    @Test void missingPageUsesOne() { assertEquals(1, InputRules.page(null)); }
    @Test void missingSizeUsesFive() { assertEquals(5, InputRules.size(null)); }
    @Test void pageTwoParses() { assertEquals(2, InputRules.page(" 2 ")); }
    @Test void pageZeroRejected() { assertThrows(InputProblem.class, () -> InputRules.page("0")); }
    @Test void textPageRejected() { assertThrows(InputProblem.class, () -> InputRules.page("two")); }
    @Test void sizeTwentyAccepted() { assertEquals(20, InputRules.size("20")); }
    @Test void sizeTwentyOneRejected() { assertThrows(InputProblem.class, () -> InputRules.size("21")); }
    @Test void offsetCorrect() { assertEquals(10, InputRules.offset(3,5)); }
    @Test void blankMajorRejected() { assertThrows(InputProblem.class, () -> InputRules.major("   ")); }
    @Test void majorNormalized() { assertEquals("CS", InputRules.major(" cs ")); }
    @Test void goodEmailLowercased() { assertEquals("ana@demo.invalid", InputRules.email(" ANA@DEMO.INVALID ")); }
    @Test void invalidEmailRejected() { assertThrows(InputProblem.class, () -> InputRules.email("no-at-sign")); }
    @Test void missingIdRejected() { assertThrows(InputProblem.class, () -> InputRules.positiveId(null)); }
    @Test void negativeIdRejected() { assertThrows(InputProblem.class, () -> InputRules.positiveId("-3")); }
    @Test void validIdAccepted() { assertEquals(42, InputRules.positiveId("42")); }
    @Test void courseCodeUppercase() { assertEquals("CS-101", InputRules.courseCode("cs-101")); }
    @Test void badCourseCodeRejected() { assertThrows(InputProblem.class, () -> InputRules.courseCode("CS 101")); }
    @Test void goodSemesterAccepted() { assertEquals("2026-FALL", InputRules.semester("2026-FALL")); }
    @Test void invalidSemesterRejected() { assertThrows(InputProblem.class, () -> InputRules.semester("spring")); }
    @Test void keywordUppercase() { assertEquals("JAVA", InputRules.keyword(" java ")); }
    @Test void wildcardsRejected() { assertThrows(InputProblem.class, () -> InputRules.keyword("%")); }
    @Test void titleTooLongRejected() { assertThrows(InputProblem.class, () -> InputRules.required("x".repeat(101), "title", 100)); }
    @Test void usernameLowercased() { assertEquals("ana.lee", InputRules.username(" Ana.Lee ")); }
    @Test void shortUsernameRejected() { assertThrows(InputProblem.class, () -> InputRules.username("ab")); }
    @Test void usernameWithSpaceRejected() { assertThrows(InputProblem.class, () -> InputRules.username("has space")); }
    @Test void goodPasswordAccepted() { assertEquals("abcdefg1", InputRules.password("abcdefg1")); }
    @Test void shortPasswordRejected() { assertThrows(InputProblem.class, () -> InputRules.password("short1")); }
    @Test void passwordNeedsDigit() { assertThrows(InputProblem.class, () -> InputRules.password("onlyletters")); }
    @Test void passwordNeedsLetter() { assertThrows(InputProblem.class, () -> InputRules.password("12345678")); }
    @Test void gradeRange() { assertEquals(100, InputRules.grade(100)); assertNull(InputRules.grade(null)); }
    @Test void gradeAbove100Rejected() { assertThrows(InputProblem.class, () -> InputRules.grade(101)); }
}
