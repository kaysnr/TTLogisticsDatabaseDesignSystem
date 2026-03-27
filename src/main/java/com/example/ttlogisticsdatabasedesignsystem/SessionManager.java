package com.example.ttlogisticsdatabasedesignsystem;

public class SessionManager {
    public static String currentUserFullName = null;

    public static void setCurrentUserFullName(String fullName) {
        currentUserFullName = fullName;
    }

    public static String getCurrentUserFullName() {
        return currentUserFullName;
    }

    public static void clear() {
        currentUserFullName = null;
    }
}