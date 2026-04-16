package com.pppr.stock_trading_app.service;

import com.pppr.stock_trading_app.factory.UserFactory;
import com.pppr.stock_trading_app.model.*;
import com.pppr.stock_trading_app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Authentication service — handles registration, login, logout.
 * Uses UserFactory (Factory Pattern) for creating users.
 * Uses BCrypt for password hashing.
 * Implements simple session-based auth with in-memory token store.
 */
@Service
public class AuthenticationService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PortfolioRepository portfolioRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Autowired
    private SettingsRepository settingsRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Simple in-memory session store: token -> userId
    private final Map<String, String> sessionStore = new HashMap<>();

    /**
     * Register a new user. Creates associated Portfolio, UserProfile, and Settings
     * for Investor types (Creator GRASP principle).
     */
    public Map<String, Object> register(String name, String email, String password, String phoneNumber, String userType) {
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already registered");
        }

        // Hash the password before storing
        String hashedPassword = passwordEncoder.encode(password);

        // Factory Pattern: create the correct User subtype
        User user = UserFactory.createUser(userType, name, email, hashedPassword);
        user.setPhoneNumber(phoneNumber);
        User savedUser = userRepository.save(user);

        // Creator GRASP: Investor creation triggers creation of Portfolio, Profile, Settings
        if (savedUser instanceof Investor investor) {
            Portfolio portfolio = new Portfolio();
            portfolio.setInvestor(investor);
            portfolioRepository.save(portfolio);

            UserProfile profile = new UserProfile();
            profile.setInvestor(investor);
            profile.setFullName(name);
            userProfileRepository.save(profile);

            Settings settings = new Settings();
            settings.setInvestor(investor);
            settingsRepository.save(settings);
        }

        // Generate session token
        String token = UUID.randomUUID().toString();
        sessionStore.put(token, savedUser.getUserId());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", savedUser.getUserId());
        result.put("name", savedUser.getName());
        result.put("email", savedUser.getEmail());
        result.put("userType", userType);
        return result;
    }

    /**
     * Login with email and password. Returns session token.
     */
    public Map<String, Object> login(String email, String password) {
        Optional<User> optUser = userRepository.findByEmail(email);
        if (optUser.isEmpty()) {
            throw new RuntimeException("Invalid email or password");
        }

        User user = optUser.get();

        // Verify hashed password
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        String token = UUID.randomUUID().toString();
        sessionStore.put(token, user.getUserId());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", user.getUserId());
        result.put("name", user.getName());
        result.put("email", user.getEmail());
        if (user instanceof com.pppr.stock_trading_app.model.Expert) result.put("userType", "EXPERT");
        else if (user instanceof com.pppr.stock_trading_app.model.Investor) result.put("userType", "INVESTOR");
        else result.put("userType", "GUEST");
        return result;
    }

    /**
     * Validate a session token and return the userId if valid.
     */
    public String validateToken(String token) {
        return sessionStore.get(token);
    }

    /**
     * Logout — remove token from session store.
     */
    public void logout(String token) {
        sessionStore.remove(token);
    }

    /**
     * Get the User entity for a given session token.
     */
    public User getUserFromToken(String token) {
        String userId = validateToken(token);
        if (userId == null) return null;
        return userRepository.findByUserId(userId).orElse(null);
    }
}
