package br.com.jdbcpp.util.extension.oracle;

import br.com.jdbcpp.util.extension.DBTestContainerExtension;
import oracle.jdbc.pool.OracleDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.oracle.OracleContainer;

import javax.sql.DataSource;
import java.time.Duration;

import static java.util.Objects.isNull;

public class OracleTestContainerExtension
        extends DBTestContainerExtension<OracleDBContainer, OracleContainer>
        implements BeforeAllCallback, BeforeEachCallback {

    private static final OracleContainer CONTAINER = new OracleContainer("gvenzl/oracle-free:23-slim")
            .withStartupTimeout(Duration.ofSeconds(180));
    private static final Object LIFECYCLE_LOCK = new Object();
    private static boolean migrated;
    private static OracleTestDataSource dataSource;

    public OracleTestContainerExtension() {
        super(CONTAINER, OracleDBContainer.class, OracleContainer.class);
    }

    @Override
    public void beforeAll(final ExtensionContext context) throws Exception {
        synchronized (LIFECYCLE_LOCK) {
            if (!CONTAINER.isRunning()) {
                CONTAINER.start();
                migrated = false;
            }
            if (!migrated) {
                runFlyway("classpath:db/migration/oracle");
                migrated = true;
            }
        }
        injectContainerInstance(context.getRequiredTestClass());
    }

    @Override
    public void beforeEach(final ExtensionContext context) throws Exception {
        try (final var connection = dataSource().getConnection();
             final var statement = connection.createStatement()) {

            for (final var table : TABLES) {
                statement.execute(
                        String.format("TRUNCATE TABLE %s", table)
                );
            }
        }
    }

    @Override
    protected void runFlyway(final String resource) {
        final var flyway = Flyway.configure()
                .dataSource(newPhysicalDataSource())
                .cleanDisabled(false)
                .locations(resource)
                .load();
        flyway.migrate();
    }

    @Override
    protected DataSource getDataSource() {
        return dataSource();
    }

    public static synchronized DataSource dataSource() {
        if (isNull(dataSource)) {
            dataSource = new OracleTestDataSource(newPhysicalDataSource());
        }
        return dataSource;
    }

    private static OracleDataSource newPhysicalDataSource() {
        try {
            final var oracleDataSource = new OracleDataSource();
            oracleDataSource.setURL(CONTAINER.getJdbcUrl());
            oracleDataSource.setUser(CONTAINER.getUsername());
            oracleDataSource.setPassword(CONTAINER.getPassword());
            return oracleDataSource;
        } catch (final Exception e) {
            throw new IllegalStateException("Could not create Oracle DataSource", e);
        }
    }
}
