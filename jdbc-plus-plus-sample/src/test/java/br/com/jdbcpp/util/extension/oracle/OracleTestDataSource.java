package br.com.jdbcpp.util.extension.oracle;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import static java.util.Objects.isNull;

final class OracleTestDataSource implements DataSource {

    private static final int MAX_CONNECTIONS = 8;
    private static final long BORROW_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(30);

    private final DataSource physicalDataSource;
    private final Deque<Connection> idleConnections = new ArrayDeque<>();
    private int createdConnections;
    private boolean closed;

    OracleTestDataSource(final DataSource physicalDataSource) {
        this.physicalDataSource = physicalDataSource;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return wrap(borrow(null, null));
    }

    @Override
    public Connection getConnection(final String username, final String password) throws SQLException {
        return wrap(borrow(username, password));
    }

    private synchronized Connection borrow(final String username, final String password) throws SQLException {
        if (closed) {
            throw new SQLException("Oracle test connection pool is closed");
        }

        final long deadline = System.nanoTime() + BORROW_TIMEOUT_NANOS;
        while (true) {
            while (!idleConnections.isEmpty()) {
                final var connection = idleConnections.removeFirst();
                if (isUsable(connection)) {
                    return connection;
                }
                closeQuietly(connection);
                createdConnections--;
            }

            if (createdConnections < MAX_CONNECTIONS) {
                createdConnections++;
                try {
                    return isNull(username)
                            ? physicalDataSource.getConnection()
                            : physicalDataSource.getConnection(username, password);
                } catch (final SQLException | RuntimeException e) {
                    createdConnections--;
                    throw e;
                }
            }

            final long remainingNanos = deadline - System.nanoTime();
            if (remainingNanos <= 0) {
                throw new SQLException("Timed out waiting for an Oracle test connection");
            }

            try {
                TimeUnit.NANOSECONDS.timedWait(this, remainingNanos);
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new SQLException("Interrupted waiting for an Oracle test connection", e);
            }
        }
    }

    private boolean isUsable(final Connection connection) {
        try {
            return !connection.isClosed() && connection.isValid(1);
        } catch (final SQLException e) {
            return false;
        }
    }

    private boolean isOpen(final Connection connection) {
        try {
            return !connection.isClosed();
        } catch (final SQLException e) {
            return false;
        }
    }

    private void release(final Connection connection) {
        if (!isOpen(connection)) {
            closeQuietly(connection);
            synchronized (this) {
                createdConnections--;
                notifyAll();
            }
            return;
        }

        synchronized (this) {
            if (closed) {
                closeQuietly(connection);
                createdConnections--;
            } else {
                idleConnections.addFirst(connection);
            }
            notifyAll();
        }
    }

    private Connection wrap(final Connection physicalConnection) {
        final var logicallyClosed = new AtomicBoolean();

        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    final var methodName = method.getName();

                    if ("close".equals(methodName)) {
                        if (logicallyClosed.compareAndSet(false, true)) {
                            release(physicalConnection);
                        }
                        return null;
                    }
                    if ("isClosed".equals(methodName)) {
                        return logicallyClosed.get() || physicalConnection.isClosed();
                    }
                    if ("equals".equals(methodName)) {
                        return proxy == args[0];
                    }
                    if ("hashCode".equals(methodName)) {
                        return System.identityHashCode(proxy);
                    }
                    if ("toString".equals(methodName)) {
                        return "PooledOracleConnection[" + physicalConnection + "]";
                    }
                    if ("unwrap".equals(methodName)) {
                        final var type = (Class<?>) args[0];
                        if (type.isInstance(proxy)) {
                            return proxy;
                        }
                        return physicalConnection.unwrap(type);
                    }
                    if ("isWrapperFor".equals(methodName)) {
                        final var type = (Class<?>) args[0];
                        return type.isInstance(proxy) || physicalConnection.isWrapperFor(type);
                    }
                    if (logicallyClosed.get()) {
                        throw new SQLException("Oracle test connection is closed");
                    }

                    try {
                        return isNull(args)
                                ? method.invoke(physicalConnection)
                                : method.invoke(physicalConnection, args);
                    } catch (final InvocationTargetException e) {
                        throw e.getCause();
                    }
                }
        );
    }

    @Override
    public PrintWriter getLogWriter() throws SQLException {
        return physicalDataSource.getLogWriter();
    }

    @Override
    public void setLogWriter(final PrintWriter out) throws SQLException {
        physicalDataSource.setLogWriter(out);
    }

    @Override
    public void setLoginTimeout(final int seconds) throws SQLException {
        physicalDataSource.setLoginTimeout(seconds);
    }

    @Override
    public int getLoginTimeout() throws SQLException {
        return physicalDataSource.getLoginTimeout();
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        return physicalDataSource.getParentLogger();
    }

    @Override
    public <T> T unwrap(final Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        return physicalDataSource.unwrap(iface);
    }

    @Override
    public boolean isWrapperFor(final Class<?> iface) throws SQLException {
        return iface.isInstance(this) || physicalDataSource.isWrapperFor(iface);
    }

    private static void closeQuietly(final Connection connection) {
        try {
            connection.close();
        } catch (final SQLException ignored) {
            // best effort cleanup for test infrastructure
        }
    }
}
