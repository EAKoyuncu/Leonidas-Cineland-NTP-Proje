package com.leonidascineland.model;

/**
 * Standard cinema customer user.
 */
public class CustomerUser extends AbstractUser {

    public CustomerUser(int id, String username, String fullName, String email,
                        String passwordHash, String avatarPath, String createdAt) {
        super(id, username, fullName, email, passwordHash, ROLE_USER, avatarPath, false, null, createdAt);
    }

    protected CustomerUser(int id, String username, String fullName, String email,
                           String passwordHash, String avatarPath,
                           boolean student, String studentDocPath, String createdAt) {
        super(id, username, fullName, email, passwordHash, ROLE_USER, avatarPath, student, studentDocPath, createdAt);
    }

    @Override
    public boolean canAccessAdminPanel() {
        return false;
    }

    @Override
    public String getRoleBadgeKey() {
        return "role.user";
    }
}