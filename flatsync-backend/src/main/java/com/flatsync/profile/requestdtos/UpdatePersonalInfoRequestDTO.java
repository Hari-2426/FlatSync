package com.flatsync.profile.requestdtos;

import com.flatsync.profile.enums.Gender;
import com.flatsync.profile.enums.Occupation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePersonalInfoRequestDTO {

    @NotBlank(message = "Full name is required.")
    @Size(min = 2, max = 80, message = "Full name must be between 2 and 80 characters.")
    private String fullName;

    @Size(max = 20, message = "Mobile number is too long.")
    private String mobileNumber;

    @Past(message = "Date of birth must be in the past.")
    private LocalDate dateOfBirth;

    private Gender gender;

    @NotNull(message = "Occupation is required.")
    private Occupation occupation;

    @NotBlank(message = "Current city is required.")
    @Size(min = 2, max = 100, message = "Current city must be between 2 and 100 characters.")
    private String currentCity;

    @Size(max = 300, message = "Short bio must be 300 characters or fewer.")
    private String bio;
}
