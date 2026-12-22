package com.leonidascineland.model;

/**
 * Abstract base class demonstrating OOP Inheritance and Polymorphism
 * for user accounts in Leonidas Cineland.
 */
public abstract class AbstractUser {
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final double STUDENT_DISCOUNT_RATE = 0.30;

    private int id;
    private String username;
    private String fullName;
    private String email;
    private String passwordHash;
    private String role;
    private String avatarPath;
    private boolean student;
    private String studentDocPath;
    private String createdAt;

    protected AbstractUser(int id, String username, String fullName, String email,
                           String passwordHash, String role, String avatarPath, String createdAt) {
        this(id, username, fullName, email, passwordHash, role, avatarPath, false, null, createdAt);
    }

    protected AbstractUser(int id, String username, String fullName, String email,
                           String passwordHash, String role, String avatarPath,
                           boolean student, String studentDocPath, String createdAt) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.avatarPath = (avatarPath == null || avatarPath.isBlank())
                ? "resource:/assets/avatars/avatar_spartan.png" : avatarPath;
        this.student = student;
        this.studentDocPath = (studentDocPath == null || studentDocPath.isBlank()) ? null : studentDocPath;
        this.createdAt = createdAt;
    }

    public abstract boolean canAccessAdminPanel();

    public abstract String getRoleBadgeKey();

    /**
     * Polymorphic ticket discount rate (0.0 for regular/admin users, 0.30 for verified student users).
     */
    public double getTicketDiscountRate() {
        return student ? STUDENT_DISCOUNT_RATE : 0.0;
    }

    /**
     * Calculates the final unit ticket price after applying this user's discount rate.
     */
    public double calculateTicketPrice(double basePrice) {
        if (basePrice <= 0.0) return 0.0;
        double discounted = basePrice * (1.0 - getTicketDiscountRate());
        return Math.round(discounted * 100.0) / 100.0;
    }

    public static AbstractUser fromRole(int id, String username, String fullName, String email,
                                        String passwordHash, String role, String avatarPath, String createdAt) {
        return fromRole(id, username, fullName, email, passwordHash, role, avatarPath, false, null, createdAt);
    }

    public static AbstractUser fromRole(int id, String username, String fullName, String email,
                                        String passwordHash, String role, String avatarPath,
                                        boolean isStudent, String studentDocPath, String createdAt) {
        if (ROLE_ADMIN.equalsIgnoreCase(role)) {
            return new AdminUser(id, username, fullName, email, passwordHash, avatarPath, createdAt);
        }
        if (isStudent) {
            return new StudentUser(id, username, fullName, email, passwordHash, avatarPath, studentDocPath, createdAt);
        }
        return new CustomerUser(id, username, fullName, email, passwordHash, avatarPath, createdAt);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }

    public boolean isStudent() { return student; }
    public void setStudent(boolean student) { this.student = student; }

    public String getStudentDocPath() { return studentDocPath; }
    public void setStudentDocPath(String studentDocPath) { this.studentDocPath = studentDocPath; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}