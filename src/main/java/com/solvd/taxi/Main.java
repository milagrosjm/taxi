package com.solvd.taxi;

import java.io.IOException;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

import com.solvd.taxi.enums.*;
import com.solvd.taxi.functionalInterface.*;
import com.solvd.taxi.model.trip.*;
import com.solvd.taxi.model.exception.*;
import com.solvd.taxi.model.generics.Pair;
import com.solvd.taxi.model.generics.ServiceResult;
import com.solvd.taxi.model.location.*;
import com.solvd.taxi.model.payment.*;
import com.solvd.taxi.model.person.*;
import com.solvd.taxi.model.vehicle.*;
import com.solvd.taxi.pricing.*;
import com.solvd.taxi.service.*;
import com.solvd.taxi.threads.*;
import com.solvd.taxi.util.*;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Main {

    public static final Logger LOGGER = LogManager.getLogger(Main.class);

    public static void main(String[] args) throws InterruptedException {

        // =========================
        // SETUP
        // =========================

        Vehicle[] vehicles = {
            new Car("EJL768", "Corsa", Set.of(VehicleFeature.AIR_CONDITIONING)),
            new Motocycle("EJL123", "Honda", Set.of())
        };

        List<Driver> drivers = new ArrayList<>();

        for (int i = 0; i < 7; i++) {
            drivers.add(new Driver(
                "Driver" + i,
                "Test",
                1000 + i,
                LocalDate.now(),
                "1234567",
                "driver@gmail.com",
                vehicles,
                DriverStatus.AVAILABLE,
                new PointLocation(1, 1),
                DriverRating.FOUR_STARS
            ));
        }

        Passenger passenger = new Passenger(
            "Julian", "Perez", 123,
            LocalDate.now(), "123", "mail",
            new DebitCardPayment(),
            new PointLocation(1, 1)
        );

        PointLocation A = new PointLocation(1, 1);
        PointLocation B = new PointLocation(5, 5);

        DiscountStrategy discount = r ->
            (r.getRequestTime().getHour() >= 22) ? 50 : 0;

        PriceCalculator priceCalculator = new PriceCalculator(150, 30, discount);

        DistanceCalculator distance = (a, b) -> {
            double dx = a.x() - b.x();
            double dy = a.y() - b.y();
            return Math.sqrt(dx * dx + dy * dy);
        };

        TripService<Driver, RequestTrip, Trip> service =
            new TripService<>(priceCalculator, distance);

        // =========================
        // 1. SIMULATE A SINGLE TRIP
        // =========================
        System.out.println("===== SIMULATE SINGLE TRIP =====");

        Deque<Trip> tripHistory = new ArrayDeque<>();
        Set<Passenger> passengers = new HashSet<>();
        passengers.add(passenger);

        Map<Driver, Vehicle[]> driverVehicles = new HashMap<>();
        driverVehicles.put(drivers.get(0), vehicles);

        try {
            Trip trip = service.createTrip(
                new RequestTrip(passenger, A, B, LocalDateTime.now(), new NormalTrip()),
                drivers,
                ds -> ds.stream()
                        .filter(d -> d.getStatus() == DriverStatus.AVAILABLE)
                        .findFirst()
                        .map(d -> {
                            d.setStatus(DriverStatus.OCCUPIED);
                            return d;
                        })
                        .orElseThrow(() -> new DriverNotAvailable("No drivers available"))
            );

            tripHistory.push(trip);

            ServiceResult<Trip> result =
                new ServiceResult<>(trip, "Trip created successfully");

            Trip createdTrip = result.data();

            Pair<Driver, Vehicle[]> driverVehiclePair =
                new Pair<>(createdTrip.getDriver(), vehicles);

            // 🔥 TUS LOGS ORIGINALES (RESTAURADOS)
            LOGGER.info("Driver: " +
                createdTrip.getDriver().getName() + " " +
                createdTrip.getDriver().getLastName());

            LOGGER.info("Driver " +
                driverVehiclePair.key().getName() +
                " has vehicles: " +
                driverVehiclePair.value().length);

            LOGGER.info("Price: " + createdTrip.getPrice());
            LOGGER.info("Waiting time: " + createdTrip.getWaitingTime());
            LOGGER.info("Traveling time: " + createdTrip.getTravelingTime());

            LOGGER.info("Passengers registered: " + passengers.size());
            LOGGER.info("Trips in history: " + tripHistory.size());

        } catch (Exception e) {
            LOGGER.error(e.getMessage());
        }

        // =========================
        // 2. REFLECTION
        // =========================
        System.out.println("===== REFLECTION =====");

        ReflectionUtils.logAnnotatedMethods(service)
            .forEach(m -> System.out.println(m.name() + " | " + m.level()));

        // =========================
        // 3. THREADS
        // =========================
        System.out.println("===== THREADS =====");

        Thread t1 = new PrinterThread("Thread-Extends");
        Thread t2 = new Thread(new PrinterRunnable(), "Thread-Runnable");

        t1.start();
        t2.start();

        t1.join();
        t2.join();

        // =========================
        // 4. POOL
        // =========================
        System.out.println("===== CONCURRENT TRIPS =====");

        ExecutorService executor = Executors.newFixedThreadPool(7);

        for (int i = 0; i < 7; i++) {
            executor.submit(() -> {
                try {
                    Trip trip = service.createTrip(
                        new RequestTrip(passenger, A, B, LocalDateTime.now(), new NormalTrip()),
                        drivers,
                        ds -> ds.stream()
                                .filter(d -> d.getStatus() == DriverStatus.AVAILABLE)
                                .findFirst()
                                .orElseThrow(() -> new DriverNotAvailable("No drivers"))
                    );

                    System.out.println("Trip OK: " + trip.getPrice());

                } catch (Exception e) {
                    System.err.println("Error: " + e.getMessage());
                }
            });
        }

        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        // =========================
        // 5. COMPLETABLE FUTURE
        // =========================
        System.out.println("===== COMPLETABLE FUTURE =====");

        ExecutorService executor2 = Executors.newFixedThreadPool(7);

        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (int i = 0; i < 7; i++) {

            CompletableFuture<Void> f = CompletableFuture
                .supplyAsync(() -> {
                    try {
                        return service.createTrip(
                            new RequestTrip(passenger, A, B, LocalDateTime.now(), new NormalTrip()),
                            drivers,
                            ds -> ds.stream()
                                    .filter(d -> d.getStatus() == DriverStatus.AVAILABLE)
                                    .findFirst()
                                    .orElseThrow(() -> new DriverNotAvailable("No drivers"))
                        );
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }, executor2)
                .thenAccept(trip ->
                    System.out.println("CF Trip: " + trip.getPrice())
                )
                .exceptionally(ex -> {
                    System.err.println("Fallback: " + ex.getMessage());
                    return null;
                });

            futures.add(f);
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        executor2.shutdown();

        // =========================
        // 6. WORD COUNTER
        // =========================
        System.out.println("===== WORD COUNTER =====");

        try {
            FileAnalysis.countWordsFromFile(
                "src/main/resources/input.txt",
                "src/main/resources/output.txt",
                Arrays.asList("QA", "testing")
            );
        } catch (IOException e) {
            LOGGER.error(e.getMessage());
        }
    }
}