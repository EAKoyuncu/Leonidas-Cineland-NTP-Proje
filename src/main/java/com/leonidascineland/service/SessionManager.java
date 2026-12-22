package com.leonidascineland.service;

import com.leonidascineland.model.AbstractUser;

import java.util.ArrayList;
import java.util.List;

/**
 * Singleton SessionManager implementing the Observer pattern for authentication state changes.
 */
public final class SessionManager {
    public interface SessionListener {
        void onSessionChanged(AbstractUser currentUser);
    }

    private static SessionManager instance;
    private AbstractUser currentUser;
    private final List<SessionListener> listeners = new ArrayList<>();

    private SessionManager() {}

    public static synchronized SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public AbstractUser getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null && currentUser.canAccessAdminPanel();
    }

    public void login(AbstractUser user) {
        this.currentUser = user;
        notifyListeners();
    }

    public void updateCurrentUser(AbstractUser updatedUser) {
        this.currentUser = updatedUser;
        notifyListeners();
    }

    public void logout() {
        this.currentUser = null;
        notifyListeners();
    }

    public void addListener(SessionListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(SessionListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        for (SessionListener l : new ArrayList<>(listeners)) {
            l.onSessionChanged(currentUser);
        }
    }
}