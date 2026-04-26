package com.solvd.taxi.model.connection;

public class Connection {
    private final int id;

    public Connection(int id) {
        this.id = id;
    }

    public void open() {
        System.out.println("Opening connection " + id);
    }

    public void close() {
        System.out.println("Closing connection " + id);
    }

    public int getId() {
        return id;
    }
}
