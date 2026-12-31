package com.flatsync.integration.otp.service;

import com.flatsync.integration.otp.enums.OtpPurpose;
import com.flatsync.integration.otp.responsedtos.GeneratedOtpDTO;
import com.flatsync.user.entity.User;

public interface OtpService {

    GeneratedOtpDTO issueOtp(User user, OtpPurpose purpose, boolean enforceCooldown);

    void verifyAndConsume(User user, OtpPurpose purpose, String candidateOtp);

    int getExpirationMinutes();

    int getResendCooldownSeconds();
}
