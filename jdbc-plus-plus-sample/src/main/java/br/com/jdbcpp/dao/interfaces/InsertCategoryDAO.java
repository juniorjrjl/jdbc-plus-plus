package br.com.jdbcpp.dao.interfaces;

import br.com.jdbcpp.api.JDBCITypeConverterEnum;
import br.com.jdbcpp.api.method.customize.FullColumnMap;
import br.com.jdbcpp.api.method.write.Command;
import br.com.jdbcpp.api.DAO;
import br.com.jdbcpp.api.dynamic.DynamicQuery;
import br.com.jdbcpp.api.input.InputParam;
import br.com.jdbcpp.dto.category.CategoryTypeEnum;
import br.com.jdbcpp.dto.category.insert.CategoryClassDTO;
import br.com.jdbcpp.dto.category.insert.CategoryClassDTOWithIgnoreProp;
import br.com.jdbcpp.dto.category.insert.CategoryDTO;
import br.com.jdbcpp.dto.category.insert.CategoryInputTypeCustomizeDTO;
import br.com.jdbcpp.exception.CustomSQLException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

@DAO
public interface InsertCategoryDAO {

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('food', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    void insertFixData() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('mobília', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, returnRowsAffected = true)
    int insertFixDataRowsAffectedInt() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('cozinha', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, returnRowsAffected = true)
    Integer insertFixDataRowsAffectedInteger() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('tecnologia', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, returnRowsAffected = true)
    long insertFixDataRowsAffectedLongPrimitive() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES ('casa', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, returnRowsAffected = true)
    Long insertFixDataRowsAffectedLongClass() throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "id")
    long insertFixDataReturnRecord(final String name,
                                   final OffsetDateTime createdAt,
                                   final OffsetDateTime updatedAt) throws SQLException;

    @Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
    void insertInsertEnumToStringAndInt(@InputParam(statementField = "priority", enumMethodValue = "ordinal")
                                        final CategoryTypeEnum categoryOrder,
                                        @InputParam(statementField = "name")
                                        final CategoryTypeEnum categoryName) throws SQLException;

    @Command(value = "INSERT INTO categories (name) VALUES (:name:)")
    void insertInsertEnumCustomMethod(@InputParam(statementField = "name", enumMethodValue = "getEnumNameLowerCase") final CategoryTypeEnum category) throws SQLException;

    @Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
    void insertWithCustomType(final CategoryInputTypeCustomizeDTO dto) throws SQLException;

    @Command(value = "INSERT INTO categories (name, priority) VALUES (:name:, :priority:)")
    void insertSimpleWithCustomType(final String name,
                                    @InputParam(typeCustomize = JDBCITypeConverterEnum.LONG) final Long priority)
            throws SQLException;


    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "id")
    long insertFixDataReturnIdByColumnName(final CategoryDTO dto) throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "1")
    Integer insertFixDataReturnIdByColumnIndex(final CategoryClassDTO dto) throws SQLException;

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """)
    void insertFixDataClassGetterPG(final CategoryClassDTO dto) throws SQLException;

    @Command(value = "INSERT INTO categories (name) VALUES (:category_name:)", packException = CustomSQLException.class)
    void insertMappedFields(final CategoryClassDTOWithIgnoreProp dto);

    @Command(value = """
            INSERT INTO categories (name, created_at, updated_at)
            VALUES (:name:, :createdAt:, :updatedAt:)
            """, returnedDataNameOrIndex = "id")
    @FullColumnMap("mapGeneratedId")
    long insertFixDataReturnIdWithFullColumnMap(final String name,
                                                final OffsetDateTime createdAt,
                                                final OffsetDateTime updatedAt) throws SQLException;

    @Command(statementFactory = "buildInsertWithFactory")
    void insertWithFactory(final String name, final long priority) throws SQLException;

    default PreparedStatement buildInsertWithFactory(final String name,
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
    int insertWithFactoryRowsAffected(final String name, final long priority) throws SQLException;

    default PreparedStatement buildInsertWithFactoryRowsAffected(final String name,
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
    long insertWithFactoryReturningId(final String name, final long priority) throws SQLException;

    default PreparedStatement buildInsertWithFactoryReturningId(final String name,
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
    void insertWithFactoryPackedException(final String name);

    default PreparedStatement buildInsertWithFactoryPackedException(final String name,
                                                                    final Connection connection)
            throws SQLException {
        final var built = DynamicQuery.create("""
                INSERT INTO categories_missing_table (name)
                VALUES (:name:)
                """, stmt -> stmt.setString(1, name)).build();
        return built.bind(connection.prepareStatement(built.sql()));
    }

    default long mapGeneratedId(final ResultSet rs) throws SQLException {
        return rs.getLong(1);
    }

}
