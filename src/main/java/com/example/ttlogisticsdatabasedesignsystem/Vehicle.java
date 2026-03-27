package com.example.ttlogisticsdatabasedesignsystem;

public class Vehicle {
    private int vehicleId;
    private String registrationNumber;
    private String vehicleType;
    private double capacity;
    private String purchaseDate;
    private int depotId;
    private String status;

    public Vehicle() {}

    public Vehicle(int vehicleId, String registrationNumber, String vehicleType,
                   double capacity, String purchaseDate, String status) {
        this.vehicleId = vehicleId;
        this.registrationNumber = registrationNumber;
        this.vehicleType = vehicleType;
        this.capacity = capacity;
        this.purchaseDate = purchaseDate;
        this.status = status;
    }

    // Getters and Setters
    public int getVehicleId() { return vehicleId; }
    public void setVehicleId(int vehicleId) { this.vehicleId = vehicleId; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

    public double getCapacity() { return capacity; }
    public void setCapacity(double capacity) { this.capacity = capacity; }

    public String getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(String purchaseDate) { this.purchaseDate = purchaseDate; }

    public int getDepotId() { return depotId; }
    public void setDepotId(int depotId) { this.depotId = depotId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}