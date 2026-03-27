package com.example.ttlogisticsdatabasedesignsystem;

public class ReportStats {
    private int totalVehicles;
    private int activeDrivers;
    private int activeTrips;
    private int completedTrips;
    private double totalRevenue;
    private double totalMaintenanceCost;

    public ReportStats() {}

    public ReportStats(int totalVehicles, int activeDrivers, int activeTrips, int completedTrips) {
        this.totalVehicles = totalVehicles;
        this.activeDrivers = activeDrivers;
        this.activeTrips = activeTrips;
        this.completedTrips = completedTrips;
    }

    // Getters and Setters
    public int getTotalVehicles() { return totalVehicles; }
    public void setTotalVehicles(int totalVehicles) { this.totalVehicles = totalVehicles; }

    public int getActiveDrivers() { return activeDrivers; }
    public void setActiveDrivers(int activeDrivers) { this.activeDrivers = activeDrivers; }

    public int getActiveTrips() { return activeTrips; }
    public void setActiveTrips(int activeTrips) { this.activeTrips = activeTrips; }

    public int getCompletedTrips() { return completedTrips; }
    public void setCompletedTrips(int completedTrips) { this.completedTrips = completedTrips; }

    public double getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }

    public double getTotalMaintenanceCost() { return totalMaintenanceCost; }
    public void setTotalMaintenanceCost(double totalMaintenanceCost) { this.totalMaintenanceCost = totalMaintenanceCost; }
}