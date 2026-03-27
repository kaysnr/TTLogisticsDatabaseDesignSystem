package com.example.ttlogisticsdatabasedesignsystem;

public class Delivery {
    private int deliveryId;
    private String deliveryDate;
    private String origin;
    private String destination;
    private String status;
    private String clientName;
    private String vehicleReg;
    private String driverName;

    public Delivery() {}

    public Delivery(int deliveryId, String deliveryDate, String origin, String destination,
                    String status, String clientName, String vehicleReg, String driverName) {
        this.deliveryId = deliveryId;
        this.deliveryDate = deliveryDate;
        this.origin = origin;
        this.destination = destination;
        this.status = status;
        this.clientName = clientName;
        this.vehicleReg = vehicleReg;
        this.driverName = driverName;
    }

    // Getters and Setters
    public int getDeliveryId() { return deliveryId; }
    public void setDeliveryId(int deliveryId) { this.deliveryId = deliveryId; }

    public String getDeliveryDate() { return deliveryDate; }
    public void setDeliveryDate(String deliveryDate) { this.deliveryDate = deliveryDate; }

    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getVehicleReg() { return vehicleReg; }
    public void setVehicleReg(String vehicleReg) { this.vehicleReg = vehicleReg; }

    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }
}