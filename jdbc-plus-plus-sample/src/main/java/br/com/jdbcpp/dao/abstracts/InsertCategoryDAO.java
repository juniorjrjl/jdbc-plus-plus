package br.com.jdbcpp.dao.abstracts;

import br.com.jdbcpp.api.DAO;
import br.com.jdbcpp.api.JDBCITypeConverterEnum;
import br.com.jdbcpp.api.dynamic.DynamicQuery;
import br.com.jdbcpp.api.input.InputParam;
import br.com.jdbcpp.api.method.customize.FullColumnMap;
import br.com.jdbcpp.api.method.write.Command;
import br.com.jdbcpp.dto.category.CategoryTypeEnum;
import br.com.jdbcpp.dto.category.insert.CategoryClassDTO;
import br.com.jdbcpp.dto.category.insert.CategoryClassDTOWithIgnoreProp;
import br.com.jdbcpp.dto.category.insert.CategoryDTO;
import br.com.jdbcpp.dto.category.insert.CategoryInputTypeCustomizeDTO;
import br.com.jdbcpp.exception.CustomSQLException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

@DAO
public abstract class InsertCategoryDAO {

    protected final DataSource dataSource;

    public InsertCategoryDAO(final DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('food', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    public abstract void insertFixData() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('mobília', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, returnRowsAffected = true)
    public abstract int insertFixDataRowsAffectedInt() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('cozinha', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, returnRowsAffected = true)
    public abstract Integer insertFixDataRowsAffectedInteger() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('tecnologia', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, returnRowsAffected = true)
    public abstract long insertFixDataRowsAffectedLongPrimitive() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('casa', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, returnRowsAffected = true)
    public abstract Long insertFixDataRowsAffectedLongClass() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "id")
    public abstract long insertFixDataReturnRecord(final String name,
                                   final OffsetDateTime createdAt,
                                   final OffsetDateTime updatedAt) throws SQLException;

    @Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
    public abstract void insertInsertEnumToStringAndInt(@InputParam(statementField = "priority", enumMethodValue = "ordinal")
                                        final CategoryTypeEnum categoryOrder,
                                        @InputParam(statementField = "name")
                                        final CategoryTypeEnum categoryName) throws SQLException;

    @Command(value = "INSERT INTO categories (name) VALUES (:name:)")
    public abstract void insertInsertEnumCustomMethod(@InputParam(statementField = "name", enumMethodValue = "getEnumNameLowerCase") final CategoryTypeEnum category) throws SQLException;

    @Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
    public abstract void insertWithCustomType(final CategoryInputTypeCustomizeDTO dto) throws SQLException;

    @Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
    public abstract void insertSimpleWithCustomType(final String name,
                                                    @InputParam(typeCustomize = JDBCITypeConverterEnum.LONG) final Long priority)
            throws SQLException;


    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "id")
    public abstract int insertFixDataReturnIdByColumnName(final CategoryDTO dto) throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "1")
    public abstract Integer insertFixDataReturnIdByColumnIndex(final CategoryClassDTO dto) throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """)
    public abstract void insertFixDataClassGetterPG(final CategoryClassDTO dto) throws SQLException;

    @Command(value = "INSERT INTO categories (name) VALUES (:category_name:)", packException = CustomSQLException.class)
    public abstract void insertMappedFields(final CategoryClassDTOWithIgnoreProp dto);

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "id")
    @FullColumnMap("mapGeneratedId")
    public abstract long insertFixDataReturnIdWithFullColumnMap(final String name,
                                                                final OffsetDateTime createdAt,
                                                                final OffsetDateTime updatedAt) throws SQLException;

    @Command(statementFactory = "buildInsertWithFactory")
    public abstract void insertWithFactory(final String name, final long priority) throws SQLException;

    protected PreparedStatement buildInsertWithFactory(final String name,
                                                       final long priority,
                                                       final Connection connection) throws SQLException {
        final var built = DynamicQuery.create("""
                INSERT INTO categories (name, priority)
                VALUES (:name:, :priority:)
                """, stmt -> {
            stmt.setString(1, name);
            stmt.setLong(2, priority);
        }).build();
        return built.bind(connection.prepareStatement(built.sql()));
    }

    @Command(statementFactory = "buildInsertWithFactoryRowsAffected", returnRowsAffected = true)
    public abstract int insertWithFactoryRowsAffected(final String name, final long priority) throws SQLException;

    protected PreparedStatement buildInsertWithFactoryRowsAffected(final String name,
                                                                   final long priority,
                                                                   final Connection connection) throws SQLException {
        final var built = DynamicQuery.create("""
                INSERT INTO categories (name, priority)
                VALUES (:name:, :priority:)
                """, stmt -> {
            stmt.setString(1, name);
            stmt.setLong(2, priority);
        }).build();
        return built.bind(connection.prepareStatement(built.sql()));
    }

    @Command(statementFactory = "buildInsertWithFactoryReturningId", returnedDataNameOrIndex = "id")
    public abstract long insertWithFactoryReturningId(final String name, final long priority) throws SQLException;

    protected PreparedStatement buildInsertWithFactoryReturningId(final String name,
                                                                  final long priority,
                                                                  final Connection connection) throws SQLException {
        final var built = DynamicQuery.create("""
                INSERT INTO categories (name, priority)
                VALUES (:name:, :priority:)
                """, stmt -> {
            stmt.setString(1, name);
            stmt.setLong(2, priority);
        }).build();
        return built.bind(connection.prepareStatement(built.sql(), new String[]{"id"}));
    }

    @Command(statementFactory = "buildInsertWithFactoryPackedException",
            packException = CustomSQLException.class)
    public abstract void insertWithFactoryPackedException(final String name);

    protected PreparedStatement buildInsertWithFactoryPackedException(final String name,
                                                                      final Connection connection)
            throws SQLException {
        final var built = DynamicQuery.create("""
                INSERT INTO categories_missing_table (name)
                VALUES (:name:)
                """, stmt -> stmt.setString(1, name)).build();
        return built.bind(connection.prepareStatement(built.sql()));
    }

    protected long mapGeneratedId(final ResultSet rs) throws SQLException {
        return rs.getLong(1);
    }

}
