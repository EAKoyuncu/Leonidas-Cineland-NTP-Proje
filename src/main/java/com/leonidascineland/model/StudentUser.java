package com.leonidascineland.model;

/**
 * Verified student customer account who uploaded a student certificate during registration
 * and receives a 30% discount on all cinema ticket purchases.
 */
public class StudentUser extends CustomerUser {

    public StudentUser(int id, String username, String fullName, String email,
                       String passwordHash, String avatarPath, String studentDocPath, String createdAt) {
        super(id, username, fullName, email, passwordHash, avatarPath, true, studentDocPath, createdAt);
    }

    @Override
    public double getTicketDiscountRate() {
        return STUDENT_DISCOUNT_RATE;
    }

    @Override
    public String getRoleBadgeKey() {
        return "role.student";
    }
}
