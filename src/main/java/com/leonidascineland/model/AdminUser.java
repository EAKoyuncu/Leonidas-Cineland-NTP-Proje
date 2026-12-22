package com.leonidascineland.model;

/**
 * Administrator user with full cinema, movie, hall, showtime, and booking management privileges.
 */
public class AdminUser extends AbstractUser {

    public AdminUser(int id, String username, String fullName, String email,
                     String passwordHash, String avatarPath, String createdAt) {
        super(id, username, fullName, email, passwordHash, ROLE_ADMIN, avatarPath, createdAt);
    }

    @Override
    public boolean canAccessAdminPanel() {
        return true;
    }

    @Override
    public String getRoleBadgeKey() {
        return "role.admin";
    }
}