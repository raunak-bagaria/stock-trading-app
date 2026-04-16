package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.model.UserProfile;
import com.pppr.stock_trading_app.repository.UserProfileRepository;
import com.pppr.stock_trading_app.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserProfileService {

    @Autowired
    private UserProfileRepository userProfileRepository;

    public Optional<UserProfile> getProfile(String userId) {
        return userProfileRepository.findByInvestor_UserId(userId);
    }

    public UserProfile updateProfile(String userId, UserProfile updatedProfile) {
        UserProfile profile = userProfileRepository.findByInvestor_UserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found for user: " + userId));

        if (updatedProfile.getFullName() != null) profile.setFullName(updatedProfile.getFullName());
        if (updatedProfile.getAddress() != null) profile.setAddress(updatedProfile.getAddress());
        if (updatedProfile.getDateOfBirth() != null) profile.setDateOfBirth(updatedProfile.getDateOfBirth());
        if (updatedProfile.getProfilePicture() != null) profile.setProfilePicture(updatedProfile.getProfilePicture());
        if (updatedProfile.getInvestmentGoals() != null) profile.setInvestmentGoals(updatedProfile.getInvestmentGoals());
        if (updatedProfile.getRiskProfile() != null) profile.setRiskProfile(updatedProfile.getRiskProfile());

        return userProfileRepository.save(profile);
    }
}
