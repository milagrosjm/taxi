package com.solvd.taxi.model.connection;

import java.util.concurrent.*;

public class ConnectionPool {

    private final BlockingQueue<Connection> pool;

    private ConnectionPool(int size) {
        pool = new ArrayBlockingQueue<>(size);
        for (int i = 1; i <= size; i++) {
            pool.add(new Connection(i));
        }
    }

    private static class Holder {
        private static final ConnectionPool INSTANCE = new ConnectionPool(5);
    }

    public static ConnectionPool getInstance() {
        return Holder.INSTANCE;
    }

    public Connection acquire() throws InterruptedException {
        Connection conn = pool.take();
        conn.open();
        return conn;
    }

    public void release(Connection connection) {
        connection.close();
        pool.offer(connection);
    }
}
