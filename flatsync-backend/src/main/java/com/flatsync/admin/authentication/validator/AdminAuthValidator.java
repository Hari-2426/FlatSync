package com.flatsync.admin.authentication.validator;

import com.flatsync.admin.authentication.constants.AdminAuthConstants;
import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class AdminAuthValidator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern UPPER = Pattern.compile("[A-Z]");
    private static final Pattern LOWER = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL = Pattern.compile("[^A-Za-z0-9]");

    public String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public String normalizeName(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s{2,}", " ");
    }

    public void validatePassword(String password) {
        boolean ok = password != null
                && password.length() >= 12
                && password.length() <= 128
                && UPPER.matcher(password).find()
                && LOWER.matcher(password).find()
                && DIGIT.matcher(password).find()
                && SPECIAL.matcher(password).find();
        if (!ok) {
            throw new BadRequestException("WEAK_PASSWORD", AdminAuthConstants.PASSWORD_POLICY_MSG);
        }
    }

    public String generateOpaqueToken() {
        byte[] bytes = new byte[36];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String sha256(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
