package com.flatsync.integration.otp;

import com.flatsync.integration.otp.entity.Otp;
import com.flatsync.integration.otp.enums.OtpPurpose;
import com.flatsync.integration.otp.exception.OtpException;
import com.flatsync.integration.otp.repository.OtpRepository;
import com.flatsync.integration.otp.responsedtos.GeneratedOtpDTO;
import com.flatsync.integration.otp.serviceimpl.OtpServiceImpl;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    @Mock
    private OtpRepository otpRepository;

    @Mock
    private Environment environment;

    private OtpServiceImpl otpService;
    private User user;

    @BeforeEach
    void setUp() {
        otpService = new OtpServiceImpl(otpRepository, environment);
        String secret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
        ReflectionTestUtils.setField(otpService, "otpHmacSecretBase64", secret);
        ReflectionTestUtils.setField(otpService, "expirationMinutes", 5);
        ReflectionTestUtils.setField(otpService, "resendCooldownSeconds", 60);
        ReflectionTestUtils.setField(otpService, "maxAttempts", 5);
        ReflectionTestUtils.invokeMethod(otpService, "initKey");

        user = User.builder()
                .fullName("Ananya Sharma")
                .email("ananya@flatsync.in")
                .passwordHash("hashed")
                .role(Role.USER)
                .accountStatus(AccountStatus.PENDING_VERIFICATION)
                .emailVerified(false)
                .build();
        user.setId(UUID.randomUUID());
    }

    @Test
    void issueOtp_generatesSixDigitCodeAndStoresOnlyHash() {
        when(otpRepository.save(any(Otp.class))).thenAnswer(inv -> inv.getArgument(0));

        GeneratedOtpDTO dto = otpService.issueOtp(user, OtpPurpose.EMAIL_VERIFICATION, false);

        assertThat(dto.getPlainOtp()).matches("^\\d{6}$");
        ArgumentCaptor<Otp> captor = ArgumentCaptor.forClass(Otp.class);
        verify(otpRepository).save(captor.capture());
        verify(otpRepository).consumeAllActiveByUserAndPurpose(eq(user.getId()), eq(OtpPurpose.EMAIL_VERIFICATION), any());

        Otp saved = captor.getValue();
        assertThat(saved.getOtpHash()).isNotEqualTo(dto.getPlainOtp());
        assertThat(saved.getOtpHash()).hasSize(64); // HMAC-SHA256 hex
        assertThat(saved.getPurpose()).isEqualTo(OtpPurpose.EMAIL_VERIFICATION);
    }

    @Test
    void issueOtp_enforcesSixtySecondResendCooldown() {
        Otp recent = Otp.builder()
                .user(user)
                .otpHash("abc")
                .purpose(OtpPurpose.EMAIL_VERIFICATION)
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        recent.setCreatedAt(Instant.now().minusSeconds(15));

        when(otpRepository.findTopByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), OtpPurpose.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(recent));

        assertThatThrownBy(() -> otpService.issueOtp(user, OtpPurpose.EMAIL_VERIFICATION, true))
                .isInstanceOf(OtpException.class)
                .satisfies(ex -> {
                    OtpException oe = (OtpException) ex;
                    assertThat(oe.getCode()).isEqualTo("OTP_RESEND_COOLDOWN");
                    assertThat(oe.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                });
    }

    @Test
    void verifyAndConsume_acceptsMatchingOtpAndMarksConsumed() {
        ArgumentCaptor<Otp> captor = ArgumentCaptor.forClass(Otp.class);
        when(otpRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        GeneratedOtpDTO issued = otpService.issueOtp(user, OtpPurpose.EMAIL_VERIFICATION, false);
        Otp stored = captor.getValue();

        when(otpRepository.findLatestActiveForUpdate(user.getId(), OtpPurpose.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(stored));

        otpService.verifyAndConsume(user, OtpPurpose.EMAIL_VERIFICATION, issued.getPlainOtp());
        assertThat(stored.getConsumedAt()).isNotNull();
    }

    @Test
    void verifyAndConsume_rejectsIncorrectOtpAndIncrementsAttempts() {
        ArgumentCaptor<Otp> captor = ArgumentCaptor.forClass(Otp.class);
        when(otpRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        GeneratedOtpDTO issued = otpService.issueOtp(user, OtpPurpose.EMAIL_VERIFICATION, false);
        Otp stored = captor.getValue();
        String wrong = issued.getPlainOtp().equals("000000") ? "111111" : "000000";

        when(otpRepository.findLatestActiveForUpdate(user.getId(), OtpPurpose.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> otpService.verifyAndConsume(user, OtpPurpose.EMAIL_VERIFICATION, wrong))
                .isInstanceOf(OtpException.class)
                .hasMessageContaining("incorrect");
        assertThat(stored.getAttemptCount()).isEqualTo(1);
        assertThat(stored.getConsumedAt()).isNull();
    }

    @Test
    void verifyAndConsume_rejectsExpiredOtp() {
        Otp expired = Otp.builder()
                .user(user)
                .otpHash("deadbeef")
                .purpose(OtpPurpose.EMAIL_VERIFICATION)
                .expiresAt(Instant.now().minusSeconds(10))
                .attemptCount(0)
                .build();

        when(otpRepository.findLatestActiveForUpdate(user.getId(), OtpPurpose.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> otpService.verifyAndConsume(user, OtpPurpose.EMAIL_VERIFICATION, "123456"))
                .isInstanceOf(OtpException.class)
                .satisfies(ex -> assertThat(((OtpException) ex).getCode()).isEqualTo("OTP_EXPIRED"));
        assertThat(expired.getConsumedAt()).isNotNull();
    }

    @Test
    void verifyAndConsume_rejectsReusedOtp() {
        Otp consumed = Otp.builder()
                .user(user)
                .otpHash("deadbeef")
                .purpose(OtpPurpose.EMAIL_VERIFICATION)
                .expiresAt(Instant.now().plusSeconds(300))
                .consumedAt(Instant.now().minusSeconds(5))
                .build();

        when(otpRepository.findLatestActiveForUpdate(user.getId(), OtpPurpose.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(consumed));

        assertThatThrownBy(() -> otpService.verifyAndConsume(user, OtpPurpose.EMAIL_VERIFICATION, "123456"))
                .isInstanceOf(OtpException.class)
                .satisfies(ex -> assertThat(((OtpException) ex).getCode()).isEqualTo("OTP_ALREADY_USED"));
    }

    @Test
    void verifyAndConsume_locksAfterFifthFailedAttempt() {
        Otp stored = Otp.builder()
                .user(user)
                .otpHash("nonmatchinghashvalue")
                .purpose(OtpPurpose.EMAIL_VERIFICATION)
                .expiresAt(Instant.now().plusSeconds(300))
                .attemptCount(4)
                .build();

        when(otpRepository.findLatestActiveForUpdate(user.getId(), OtpPurpose.EMAIL_VERIFICATION))
                .thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> otpService.verifyAndConsume(user, OtpPurpose.EMAIL_VERIFICATION, "999999"))
                .isInstanceOf(OtpException.class)
                .satisfies(ex -> assertThat(((OtpException) ex).getCode()).isEqualTo("OTP_ATTEMPT_LIMIT_EXCEEDED"));
        assertThat(stored.getAttemptCount()).isEqualTo(5);
        assertThat(stored.getConsumedAt()).isNotNull();
    }
}
