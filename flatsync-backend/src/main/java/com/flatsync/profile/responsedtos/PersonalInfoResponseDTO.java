package com.flatsync.profile.responsedtos;

import com.flatsync.profile.enums.Gender;
import com.flatsync.profile.enums.Occupation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PersonalInfoResponseDTO {

    private String fullName;
    private String email;
    private boolean emailVerified;
    private String profileImageUrl;
    private String mobileNumber;
    private boolean mobileVerified;
    private LocalDate dateOfBirth;
    private Gender gender;
    private Occupation occupation;
    private String currentCity;
    private String bio;
}
