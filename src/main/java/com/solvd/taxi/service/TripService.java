package com.solvd.taxi.service;
import com.solvd.taxi.annotations.Logger;
import com.solvd.taxi.annotations.ValidateInput;
import com.solvd.taxi.enums.DriverStatus;
import com.solvd.taxi.model.connection.Connection;
import com.solvd.taxi.model.connection.ConnectionPool;
import com.solvd.taxi.model.exception.DriverNotAvailable;
import com.solvd.taxi.model.exception.InvalidLocation;
import com.solvd.taxi.model.exception.InvalidPricing;
import com.solvd.taxi.model.location.PointLocation;
import com.solvd.taxi.model.person.Driver;
import com.solvd.taxi.model.state.DriverAssignedState;
import com.solvd.taxi.model.trip.*;
import com.solvd.taxi.pricing.PriceCalculator;
import com.solvd.taxi.functionalInterface.DistanceCalculator;
import com.solvd.taxi.functionalInterface.DriverSelector;

import java.util.List;

public class TripService <D extends Driver, R extends RequestTrip, T extends Trip> {

    private PriceCalculator priceCalculator;
    private DistanceCalculator distanceCalculator;
    private final ConnectionPool pool = ConnectionPool.getInstance();

    public TripService(PriceCalculator priceCalculator, DistanceCalculator distanceCalculator){
        this.priceCalculator = priceCalculator;
        this.distanceCalculator = distanceCalculator;
    }

    public PriceCalculator getPriceCalculator(){
        return this.priceCalculator;
    }

    public void setPriceCalculator(PriceCalculator priceCalculator){
        this.priceCalculator = priceCalculator;
    }

    @ValidateInput
    @Logger("INFO")
    public T createTrip(R request, List<D> drivers, DriverSelector<D> selector) throws DriverNotAvailable, InvalidLocation, InvalidPricing {

        Connection conn = null;

        try {
                conn = pool.acquire();

                int travelingTime = this.calculateTravelingTime(
                    request.getPointA(), request.getPointB()
                );

                D driver;

                synchronized (drivers) {
                    driver = selector.select(drivers);
                }

                double distance = this.calculateDistance(
                    request.getPointA(), request.getPointB()
                );

                double price = this.priceCalculator.calculatePrice(distance, request);

                int waitingTime = this.calculateWaitingTime(driver, request.getPointA());

                DriverAssignedState assignedState = new DriverAssignedState();

                return (T) new Trip(
                    driver,
                    request,
                    distance,
                    price,
                    waitingTime,
                    travelingTime,
                    assignedState
                );

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while acquiring connection", e);

            } finally {
                if (conn != null) {
                    pool.release(conn);
                }}
    }

    @ValidateInput
    public D findDriver(List<D> drivers, PointLocation pointA) throws DriverNotAvailable{

        if (drivers == null || drivers.isEmpty()){
            throw new DriverNotAvailable("There are no drivers connected");
        }

        return drivers.stream()
                .filter(d -> d.getStatus() == DriverStatus.AVAILABLE)
                .findFirst()
                .map(d -> {
                    d.setStatus(DriverStatus.OCCUPIED);
                    return d;
                })
                .orElseThrow(() -> new DriverNotAvailable("There are no drivers available"));
    }

    private double calculateDistance(PointLocation a, PointLocation b) throws InvalidLocation {
        if (a == null || b == null) {
            throw new InvalidLocation("Location cannot be null");
        }
        return distanceCalculator.calculate(a, b);
    }

    private int calculateWaitingTime(D driver, PointLocation pointA) throws InvalidLocation{
        double distance = calculateDistance(
        driver.getLocation(),
        pointA
    );

    return (int)(distance * 2);

    }

    private int calculateTravelingTime(PointLocation pointA, PointLocation pointB) throws InvalidLocation{
        double distance = this.calculateDistance(pointA, pointB);
        return (int) (distance * 2);
    }

}
