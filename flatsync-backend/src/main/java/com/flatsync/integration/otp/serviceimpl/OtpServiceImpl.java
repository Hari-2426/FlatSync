package com.flatsync.integration.otp.serviceimpl;

import com.flatsync.integration.otp.entity.Otp;
import com.flatsync.integration.otp.enums.OtpPurpose;
import com.flatsync.integration.otp.exception.OtpException;
import com.flatsync.integration.otp.repository.OtpRepository;
import com.flatsync.integration.otp.responsedtos.GeneratedOtpDTO;
import com.flatsync.integration.otp.service.OtpService;
import com.flatsync.user.entity.User;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final OtpRepository otpRepository;
    private final Environment environment;

    @Value("${app.otp.hmac-secret:}")
    private String otpHmacSecretBase64;

    @Value("${app.otp.expiration-minutes:5}")
    private int expirationMinutes;

    @Value("${app.otp.resend-cooldown-seconds:60}")
    private int resendCooldownSeconds;

    @Value("${app.otp.max-attempts:5}")
    private int maxAttempts;

    private byte[] hmacKeyBytes;

    @PostConstruct
    void initKey() {
        if (otpHmacSecretBase64 == null || otpHmacSecretBase64.isBlank()) {
            boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
            if (isProd) {
                throw new IllegalStateException("OTP_HMAC_SECRET must be configured in the 'prod' profile.");
            }
            byte[] randomBytes = new byte[32];
            SECURE_RANDOM.nextBytes(randomBytes);
            this.hmacKeyBytes = randomBytes;
            log.warn("app.otp.hmac-secret is empty — using an ephemeral dev key. Set OTP_HMAC_SECRET for persistent OTP verification across restarts.");
        } else {
            this.hmacKeyBytes = Base64.getDecoder().decode(otpHmacSecretBase64.trim());
        }
    }

    @Override
    @Transactional
    public GeneratedOtpDTO issueOtp(User user, OtpPurpose purpose, boolean enforceCooldown) {
        Instant now = Instant.now();

        if (enforceCooldown) {
            otpRepository.findTopByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose)
                    .ifPresent(latest -> {
                        Duration elapsed = Duration.between(latest.getCreatedAt(), now);
                        long remaining = resendCooldownSeconds - elapsed.toSeconds();
                        if (remaining > 0) {
                            throw new OtpException(
                                    "OTP_RESEND_COOLDOWN",
                                    "Please wait " + remaining + " seconds before requesting another code.",
                                    HttpStatus.TOO_MANY_REQUESTS
                            );
                        }
                    });
        }

        // Invalidate previous active OTPs for this user and purpose
        otpRepository.consumeAllActiveByUserAndPurpose(user.getId(), purpose, now);

        String plainOtp = generateSixDigitOtp();
        Instant expiresAt = now.plus(Duration.ofMinutes(expirationMinutes));

        Otp otp = Otp.builder()
                .user(user)
                .otpHash(hashOtp(user.getId().toString(), purpose, plainOtp))
                .purpose(purpose)
                .expiresAt(expiresAt)
                .attemptCount(0)
                .build();

        otpRepository.save(otp);

        return GeneratedOtpDTO.builder()
                .plainOtp(plainOtp)
                .expiresAt(expiresAt)
                .expirationMinutes(expirationMinutes)
                .resendCooldownSeconds(resendCooldownSeconds)
                .build();
    }

    @Override
    @Transactional(noRollbackFor = OtpException.class)
    public void verifyAndConsume(User user, OtpPurpose purpose, String candidateOtp) {
        Instant now = Instant.now();
        Otp otp = otpRepository.findLatestActiveForUpdate(user.getId(), purpose)
                .orElseThrow(() -> new OtpException(
                        "OTP_NOT_FOUND",
                        "No active verification code found. Please request a new code.",
                        HttpStatus.BAD_REQUEST
                ));

        if (otp.isConsumed()) {
            throw new OtpException(
                    "OTP_ALREADY_USED",
                    "This verification code has already been used.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (otp.isExpired(now)) {
            otp.setConsumedAt(now);
            otpRepository.save(otp);
            throw new OtpException(
                    "OTP_EXPIRED",
                    "This verification code has expired. Please request a new one.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (otp.getAttemptCount() >= maxAttempts) {
            otp.setConsumedAt(now);
            otpRepository.save(otp);
            throw new OtpException(
                    "OTP_ATTEMPT_LIMIT_EXCEEDED",
                    "Maximum verification attempts exceeded. Please request a new code.",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        String candidateHash = hashOtp(user.getId().toString(), purpose, candidateOtp);
        boolean matches = MessageDigest.isEqual(
                otp.getOtpHash().getBytes(StandardCharsets.UTF_8),
                candidateHash.getBytes(StandardCharsets.UTF_8)
        );

        if (!matches) {
            int nextAttempts = otp.getAttemptCount() + 1;
            otp.setAttemptCount(nextAttempts);
            if (nextAttempts >= maxAttempts) {
                otp.setConsumedAt(now);
                otpRepository.save(otp);
                throw new OtpException(
                        "OTP_ATTEMPT_LIMIT_EXCEEDED",
                        "Maximum verification attempts exceeded. Please request a new code.",
                        HttpStatus.TOO_MANY_REQUESTS
                );
            }
            otpRepository.save(otp);
            throw new OtpException(
                    "OTP_INVALID",
                    "The verification code is incorrect. Please try again.",
                    HttpStatus.BAD_REQUEST
            );
        }

        otp.setConsumedAt(now);
        otpRepository.save(otp);
    }

    @Override
    public int getExpirationMinutes() {
        return expirationMinutes;
    }

    @Override
    public int getResendCooldownSeconds() {
        return resendCooldownSeconds;
    }

    private String generateSixDigitOtp() {
        int code = SECURE_RANDOM.nextInt(900_000) + 100_000;
        return Integer.toString(code);
    }

    private String hashOtp(String userId, OtpPurpose purpose, String otp) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(hmacKeyBytes, HMAC_ALGORITHM));
            String payload = userId + ":" + purpose.name() + ":" + otp;
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash OTP securely", ex);
        }
    }
}
