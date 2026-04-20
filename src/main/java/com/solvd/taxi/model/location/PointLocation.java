package com.solvd.taxi.model.location;

public record PointLocation(double x, double y) {

    @Override
    public String toString() {
        return String.format("""
                LOCATION 
                { x: %s
                  y: %s }
                """,
                x,
                y
        );
    }
}
