package com.pos.service;

import com.pos.model.User;
import com.pos.repository.NotificationRepository;
import com.pos.repository.UserRepository;

/**
 * Authentication service - handles login and session management.
 */
public class AuthService {

    private final UserRepository userRepo = new UserRepository();
    private final NotificationRepository notifRepo = new NotificationRepository();

    // Currently logged-in user (stored in memory for the session)
    private static User currentUser;

    /**
     * Attempt to log in with the given credentials.
     * Returns the User if successful, null otherwise.
     */
    public User login(String username, String password) {
        // Validate inputs
        if (username == null || username.trim().isEmpty()) return null;
        if (password == null || password.trim().isEmpty()) return null;

        // Query the database
        User user = userRepo.findByUsernameAndPassword(username.trim(), password.trim());

        if (user != null) {
            // Update last login timestamp
            userRepo.updateLastLogin(user.getId());
            currentUser = user;

            // Log the login action
            notifRepo.logActivity(user.getId(), "LOGIN",
                    user.getFullName() + " logged in", "user", user.getId());
        }

        return user;
    }

    /**
     * Log out the current user.
     */
    public void logout() {
        if (currentUser != null) {
            notifRepo.logActivity(currentUser.getId(), "LOGOUT",
                    currentUser.getFullName() + " logged out", "user", currentUser.getId());
            currentUser = null;
        }
    }

    /**
     * Get the currently logged-in user.
     */
    public static User getCurrentUser() {
        return currentUser;
    }

    /**
     * Set the current user (used internally).
     */
    public static void setCurrentUser(User user) {
        currentUser = user;
    }
}
