package com.flatsync.authentication.requestdtos;

import com.flatsync.authentication.constants.AuthConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerifyResetOtpRequestDTO {

    @NotBlank(message = "Email address is required.")
    @Email(message = "Please enter a valid email address.")
    private String email;

    @NotBlank(message = "Verification code is required.")
    @Pattern(regexp = AuthConstants.OTP_REGEX, message = "Verification code must be exactly 6 digits.")
    private String otp;
}
