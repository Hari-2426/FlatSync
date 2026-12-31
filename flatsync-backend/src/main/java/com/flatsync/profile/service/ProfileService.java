package com.flatsync.profile.service;

import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.enums.UserPurposeType;
import com.flatsync.profile.requestdtos.UpdateAddressRequestDTO;
import com.flatsync.profile.requestdtos.UpdatePersonalInfoRequestDTO;
import com.flatsync.profile.requestdtos.UpdatePurposeRequestDTO;
import com.flatsync.profile.responsedtos.AddressResponseDTO;
import com.flatsync.profile.responsedtos.PersonalInfoResponseDTO;
import com.flatsync.profile.responsedtos.ProfileCompletionResponseDTO;
import com.flatsync.profile.responsedtos.ProfilePictureResponseDTO;
import com.flatsync.profile.responsedtos.ProfileResponseDTO;
import com.flatsync.profile.responsedtos.PurposeResponseDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface ProfileService {

    UserProfile getOrCreateProfile(UUID userId);

    ProfileResponseDTO getMyProfile(UUID userId);

    PersonalInfoResponseDTO updatePersonalInfo(UUID userId, UpdatePersonalInfoRequestDTO request);

    AddressResponseDTO updateAddress(UUID userId, UpdateAddressRequestDTO request);

    PurposeResponseDTO getPurposes(UUID userId);

    PurposeResponseDTO updatePurposes(UUID userId, UpdatePurposeRequestDTO request);

    List<UserPurposeType> getPurposeList(UUID userId);

    ProfilePictureResponseDTO uploadProfilePicture(UUID userId, MultipartFile file);

    void deleteProfilePicture(UUID userId);

    ProfileCompletionResponseDTO calculateCompletion(UUID userId);
}
