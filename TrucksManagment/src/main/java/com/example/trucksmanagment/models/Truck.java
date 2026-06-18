package com.example.trucksmanagment.models;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Truck {
    private final StringProperty vin;  //
    private final StringProperty licensePlate;
    private final StringProperty truckModel;   //
    private final StringProperty currentDriver;
    private final StringProperty status;        //mzad , gzashi , saxelosno

    public Truck(String vin, String licensePlate, String truckModel, String currentDriver, String status) {
//        this.vin = vin;
//        this.licensePlate = licensePlate;
//        this.truckModel = truckModel;
//        this.currentDriver = currentDriver;
//        this.status = status;
        this.vin = new SimpleStringProperty(vin);
        this.licensePlate = new SimpleStringProperty(licensePlate);
        this.truckModel = new SimpleStringProperty(truckModel);
        this.currentDriver = new SimpleStringProperty(currentDriver);
        this.status = new SimpleStringProperty(status);
    }
    // es chirdeba java fx
    public StringProperty vinProperty() { return vin; }
    public StringProperty licensePlateProperty() { return licensePlate; }
    public StringProperty truckModelProperty() { return truckModel; }
    public StringProperty modelProperty() { return truckModel; }
    public StringProperty currentDriverProperty() { return currentDriver; }
    public StringProperty statusProperty() { return status; }

    //getterebi


    public String getVin() {
        return vin.get();
    }
    public String getLicensePlate() {
        return licensePlate.get();
    }
    public String getTruckModel() {
        return truckModel.get();
    }
    public String getModel() {
        return truckModel.get();
    }
    public String getCurrentDriver() {
        return currentDriver.get();
    }
    public String getStatus() {
        return status.get();
    }
    //setterebi
    public void setCurrentDriver(String driver){
        this.currentDriver.set(driver);
    }
    public  void setStatus(String status){
        this.status.set(status);
    }

}
