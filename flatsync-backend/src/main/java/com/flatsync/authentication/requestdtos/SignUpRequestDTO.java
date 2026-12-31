package com.flatsync.authentication.requestdtos;

import com.flatsync.authentication.constants.AuthConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignUpRequestDTO {

    @NotBlank(message = "Full name is required.")
    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters.")
    private String fullName;

    @NotBlank(message = "Email address is required.")
    @Email(message = "Please enter a valid email address.")
    @Size(max = 255, message = "Email address is too long.")
    private String email;

    @NotBlank(message = "Password is required.")
    @Pattern(regexp = AuthConstants.PASSWORD_REGEX, message = AuthConstants.PASSWORD_POLICY_MESSAGE)
    private String password;
}
