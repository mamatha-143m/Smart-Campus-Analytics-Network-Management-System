package com.smartcampus.utils;

import java.util.regex.Pattern;

/**
 * ValidationUtils - centralised input validation for forms and service layers.
 *
 * @author Smart Campus Team
 */
public final class ValidationUtils {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[6-9]\\d{9}$");
    private static final Pattern STUDENT_ID_PATTERN =
            Pattern.compile("^[A-Z]{2,4}\\d{7}$");

    private ValidationUtils() {}   // utility class

    public static boolean isNullOrBlank(String s) {
        return s == null || s.isBlank();
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    public static boolean isValidStudentId(String id) {
        return id != null && STUDENT_ID_PATTERN.matcher(id.trim()).matches();
    }

    public static boolean isValidCgpa(double cgpa) {
        return cgpa >= 0.0 && cgpa <= 10.0;
    }

    public static boolean isValidSemester(int sem) {
        return sem >= 1 && sem <= 8;
    }

    public static boolean isValidUsername(String username) {
        return username != null && username.trim().length() >= 3
                && username.trim().length() <= 50;
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    /**
     * Returns a non-null trimmed string or empty string.
     */
    public static String sanitize(String s) {
        return s == null ? "" : s.trim();
    }
}
