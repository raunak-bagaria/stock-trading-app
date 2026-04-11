package com.pppr.stock_trading_app.factory;

import com.pppr.stock_trading_app.model.*;

/**
 * Factory Design Pattern — creates the correct User subtype based on the provided type string.
 * Used by AuthenticationService.register() to instantiate users.
 * 
 * This also demonstrates the Creator GRASP Principle: the factory is the creator
 * because it has the knowledge needed to initialize User subtypes.
 */
public class UserFactory {

    public static User createUser(String type, String name, String email, String password) {
        User user;
        switch (type.toUpperCase()) {
            case "INVESTOR":
                user = new Investor();
                break;
            case "EXPERT":
                user = new Expert();
                break;
            case "GUEST":
                user = new GuestUser();
                break;
            default:
                throw new IllegalArgumentException("Unknown user type: " + type);
        }
        user.setName(name);
        user.setEmail(email);
        user.setPassword(password); // password should already be hashed
        return user;
    }
}
