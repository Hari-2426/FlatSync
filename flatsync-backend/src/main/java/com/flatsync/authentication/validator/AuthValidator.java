package com.flatsync.authentication.validator;

import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AuthValidator {

    public String normalizeEmail(String email) {
        if (email == null) {
            return "";
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public String normalizeName(String fullName) {
        if (fullName == null) {
            return "";
        }
        return fullName.trim().replaceAll("\\s{2,}", " ");
    }
}
