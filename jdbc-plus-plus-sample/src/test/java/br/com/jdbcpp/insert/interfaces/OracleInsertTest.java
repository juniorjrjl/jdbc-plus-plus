package br.com.jdbcpp.insert.interfaces;

import br.com.jdbcpp.util.DatabaseCapability;
import br.com.jdbcpp.util.extension.oracle.OracleTestContainerExtension;
import br.com.jdbcpp.util.tag.OracleTest;
import org.junit.jupiter.api.extension.ExtendWith;

import javax.sql.DataSource;
import java.util.List;

@ExtendWith(OracleTestContainerExtension.class)
@OracleTest
public class OracleInsertTest extends InsertInterfaceTest {

    @Override
    protected List<DatabaseCapability> capabilities() {
        return List.of(DatabaseCapability.GENERATED_KEYS_BY_INDEX, DatabaseCapability.NEEDS_UUID_CAST);
    }

    public DataSource getDataSource() {
        return OracleTestContainerExtension.dataSource();
    }

}
