package br.com.jdbcpp.dao.interfaces;

import br.com.jdbcpp.api.DAO;
import br.com.jdbcpp.api.dynamic.DynamicQuery;
import br.com.jdbcpp.api.method.customize.ColumnMapRange;
import br.com.jdbcpp.api.method.customize.FullColumnMap;
import br.com.jdbcpp.api.method.read.Query;
import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
import br.com.jdbcpp.dto.category.select.CategoryBuilderClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryBuilderFeaturesClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryCustomBuilderClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryCustomSetterClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryCustomTypeClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryCustomTypeRecordDTO;
import br.com.jdbcpp.dto.category.select.CategoryFilterClass;
import br.com.jdbcpp.dto.category.select.CategoryFilterMappedClass;
import br.com.jdbcpp.dto.category.select.CategoryFilterRecord;
import br.com.jdbcpp.dto.category.select.CategoryIndexedClassDTO;
import br.com.jdbcpp.dto.category.select.CategorySelectClassDTO;
import br.com.jdbcpp.dto.category.select.CategorySelectRecordDTO;
import br.com.jdbcpp.dto.category.select.CategoryStaticFactoryClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryStaticFactoryCustomTypeRecordDTO;
import br.com.jdbcpp.dto.category.select.CategoryStaticFactoryRecordDTO;
import br.com.jdbcpp.exception.CustomSQLException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.BUILDER;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.CONSTRUCTOR;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.SETTER;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.STATIC_FACTORY;

@DAO
public interface SelectCategoryGenerationDAO {

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id = :id:
            """)
    CategorySelectRecordDTO findRecordById(final long id) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    CategorySelectRecordDTO findRecordByName(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    CategorySelectClassDTO findClassByName(final String name) throws SQLException;

    @Query(value = """
            SELECT name
              FROM categories
             WHERE id = :id:
            """)
    String findNameById(final long id) throws SQLException;

    @Query(value = """
            SELECT name
              FROM categories
             WHERE id = :id:
            """)
    Optional<String> findOptionalNameById(final long id) throws SQLException;

    @Query(value = """
            SELECT name
              FROM categories
             ORDER BY id
            """)
    List<String> findAllNames() throws SQLException;

    @Query(value = """
            SELECT COUNT(*)
              FROM categories
            """)
    long countAllCategories() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id = :id:
            """)
    Optional<CategorySelectRecordDTO> findOptionalRecordById(final Long id) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    Optional<CategorySelectClassDTO> findOptionalClassByName(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    List<CategorySelectRecordDTO> findAllRecords() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    List<CategorySelectClassDTO> findAllClasses() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
            """)
    Set<CategorySelectRecordDTO> findAllRecordsAsSet() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    @ResultBuildStrategy(value = SETTER, collectionImplementationResult = LinkedList.class)
    List<CategorySelectClassDTO> findAllClassesAsLinkedList() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
            """)
    @ResultBuildStrategy(value = CONSTRUCTOR, collectionImplementationResult = LinkedHashSet.class)
    Set<CategorySelectRecordDTO> findAllRecordsAsLinkedHashSet() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE priority = :priority:
             ORDER BY id
            """)
    List<CategorySelectRecordDTO> findRecordsByPriority(final long priority) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id = :id:
               AND name = :name:
            """)
    CategorySelectRecordDTO findRecordByNameAndId(final String name, final long id) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
               AND id = :id:
            """)
    CategorySelectClassDTO findClassByIdAndName(final long id, final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
               AND id = :id:
            """)
    CategorySelectRecordDTO findRecordByWrapperIdAndName(final Long id, final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
               AND id = :id:
            """)
    CategorySelectRecordDTO findRecordByClassFilter(final CategoryFilterClass filter) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id = :id:
               AND name = :name:
            """)
    Optional<CategorySelectClassDTO> findOptionalClassByRecordFilter(final CategoryFilterRecord filter) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id = :id:
               AND name = :name:
            """)
    List<CategorySelectRecordDTO> findRecordsByRecordFilter(final CategoryFilterRecord filter) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id = :id:
               AND name = :category_name:
            """)
    CategorySelectRecordDTO findRecordByMappedClassFilter(final CategoryFilterMappedClass filter) throws SQLException;

    @Query(value = """
            SELECT id AS category_id,
                   name AS category_name,
                   priority AS category_priority,
                   created_at AS category_created_at,
                   updated_at AS category_updated_at
              FROM categories
             WHERE name = :name:
            """)
    CategoryIndexedClassDTO findIndexedClassByName(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    CategoryCustomSetterClassDTO findCustomSetterClassByName(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    CategoryCustomTypeClassDTO findCustomTypeClassByName(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    CategoryCustomTypeRecordDTO findCustomTypeRecordByName(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @ResultBuildStrategy(BUILDER)
    CategoryBuilderClassDTO findClassByNameWithBuilder(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @ResultBuildStrategy(BUILDER)
    Optional<CategoryBuilderClassDTO> findOptionalClassByNameWithBuilder(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    @ResultBuildStrategy(BUILDER)
    List<CategoryBuilderClassDTO> findAllClassesWithBuilder() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @ResultBuildStrategy(
            value = BUILDER,
            builderFactoryMethod = "newBuilder",
            builderSetterPrefix = "with",
            builderSetterSuffix = "Value",
            builderTerminalMethod = "create"
    )
    CategoryCustomBuilderClassDTO findClassByNameWithCustomBuilder(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @ResultBuildStrategy(BUILDER)
    CategoryBuilderFeaturesClassDTO findClassByNameWithBuilderFeatures(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    @ResultBuildStrategy(BUILDER)
    @ColumnMapRange(value = "toLowerCaseName", start = 2, end = 2)
    @ColumnMapRange(value = "toOffsetDateTime", start = 4, end = 5)
    List<CategoryBuilderClassDTO> findAllClassesWithBuilderAndColumnMapRange() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @ResultBuildStrategy(value = STATIC_FACTORY, factoryMethod = "of")
    CategoryStaticFactoryClassDTO findClassByNameWithStaticFactory(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @ResultBuildStrategy(value = STATIC_FACTORY, factoryMethod = "from")
    Optional<CategoryStaticFactoryRecordDTO> findOptionalRecordByNameWithStaticFactory(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    @ResultBuildStrategy(
            value = STATIC_FACTORY,
            factoryMethod = "of",
            collectionImplementationResult = LinkedList.class
    )
    List<CategoryStaticFactoryClassDTO> findAllClassesWithStaticFactory() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @ResultBuildStrategy(value = STATIC_FACTORY, factoryMethod = "from")
    CategoryStaticFactoryCustomTypeRecordDTO findCustomTypeRecordByNameWithStaticFactory(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    @ResultBuildStrategy(value = STATIC_FACTORY, factoryMethod = "from")
    @ColumnMapRange(value = "toLowerCaseName", start = 2, end = 2)
    @ColumnMapRange(value = "toOffsetDateTime", start = 4, end = 5)
    List<CategoryStaticFactoryRecordDTO> findAllRecordsWithStaticFactoryAndColumnMapRange() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    @ResultBuildStrategy(value = SETTER)
    @ColumnMapRange(value = "toLowerCaseName", start = 2, end = 2)
    @ColumnMapRange(value = "toOffsetDateTime", start = 4, end = 5)
    List<CategorySelectClassDTO> findAllClassesWithColumnMapRange() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    @ResultBuildStrategy(value = CONSTRUCTOR)
    @ColumnMapRange(value = "toLowerCaseName", start = 2, end = 2)
    @ColumnMapRange(value = "toOffsetDateTime", start = 4, end = 5)
    List<CategorySelectRecordDTO> findAllRecordsWithColumnMapRange() throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @FullColumnMap("mapCategory")
    CategorySelectClassDTO findClassByNameWithFullColumnMap(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE name = :name:
            """)
    @FullColumnMap("mapCategory")
    Optional<CategorySelectClassDTO> findOptionalClassByNameWithFullColumnMap(final String name) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             ORDER BY id
            """)
    @FullColumnMap("mapCategory")
    List<CategorySelectClassDTO> findAllClassesWithFullColumnMap() throws SQLException;

    @Query(value = """
            SELECT id
              FROM categories_missing_table
            """, packException = CustomSQLException.class)
    List<CategorySelectRecordDTO> findRecordsWithPackedException();

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id IN :ids++:
             ORDER BY id
            """)
    List<CategorySelectRecordDTO> findRecordsByIdsList(final List<Long> ids) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id IN :ids++:
             ORDER BY id
            """)
    List<CategorySelectRecordDTO> findRecordsByIdsSet(final Set<Long> ids) throws SQLException;

    @Query(value = """
            SELECT id,
                   name,
                   priority,
                   created_at,
                   updated_at
              FROM categories
             WHERE id IN :ids++:
             ORDER BY id
            """)
    List<CategorySelectRecordDTO> findRecordsByIdsArray(final Long[] ids) throws SQLException;

    @Query(statementFactory = "buildFindRecordByName")
    CategorySelectRecordDTO findRecordByNameWithFactory(final String name) throws SQLException;

    default PreparedStatement buildFindRecordByName(final String name,
                                                    final Connection connection) throws SQLException {
        final var built = DynamicQuery.create("""
                SELECT id, name, priority, created_at, updated_at
                  FROM categories
                 WHERE name = :name:
                """, stmt -> stmt.setString(1, name)).build();
        return built.bind(connection.prepareStatement(built.sql()));
    }

    @Query(statementFactory = "buildFindRecordByNameAndPriority")
    CategorySelectRecordDTO findRecordByNameAndOptionalPriority(final String name,
                                                                final long priority,
                                                                final boolean filterPriority)
            throws SQLException;

    default PreparedStatement buildFindRecordByNameAndPriority(final String name,
                                                               final long priority,
                                                               final boolean filterPriority,
                                                               final Connection connection)
            throws SQLException {
        final var built = DynamicQuery.create("""
                SELECT id, name, priority, created_at, updated_at
                  FROM categories
                 WHERE name = :name:
                """, stmt -> stmt.setString(1, name))
                .when(
                        filterPriority,
                        " AND priority = :priority:",
                        stmt -> stmt.setLong(2, priority)
                )
                .build();
        return built.bind(connection.prepareStatement(built.sql()));
    }

    @Query(statementFactory = "buildFindOptionalClassByName")
    @FullColumnMap("mapCategory")
    Optional<CategorySelectClassDTO> findOptionalClassByNameWithFactory(final String name)
            throws SQLException;

    default PreparedStatement buildFindOptionalClassByName(final String name,
                                                           final Connection connection)
            throws SQLException {
        final var built = DynamicQuery.create("""
                SELECT id, name, priority, created_at, updated_at
                  FROM categories
                 WHERE name = :name:
                """, stmt -> stmt.setString(1, name)).build();
        return built.bind(connection.prepareStatement(built.sql()));
    }

    @Query(statementFactory = "buildFindRecordsByIds")
    List<CategorySelectRecordDTO> findRecordsByIdsWithFactory(final List<Long> ids)
            throws SQLException;

    default PreparedStatement buildFindRecordsByIds(final List<Long> ids,
                                                    final Connection connection)
            throws SQLException {
        final var built = DynamicQuery.create("""
                SELECT id, name, priority, created_at, updated_at
                  FROM categories
                """)
                .append(
                        " WHERE id IN :ids++: ORDER BY id",
                        ids.size(),
                        stmt -> {
                            for (var index = 0; index < ids.size(); index++) {
                                stmt.setLong(index + 1, ids.get(index));
                            }
                        }
                )
                .build();
        return built.bind(connection.prepareStatement(built.sql()));
    }

    default String toLowerCaseName(final ResultSet rs, final int columnIndex) throws SQLException {
        return rs.getString(columnIndex).toLowerCase(Locale.ROOT);
    }

    default OffsetDateTime toOffsetDateTime(final ResultSet rs, final int columnIndex) throws SQLException {
        return rs.getObject(columnIndex, OffsetDateTime.class);
    }

    default CategorySelectClassDTO mapCategory(final ResultSet rs) throws SQLException {
        final var category = new CategorySelectClassDTO();
        category.setId(rs.getLong("id"));
        category.setName(rs.getString("name"));
        category.setPriority(rs.getLong("priority"));
        category.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        category.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return category;
    }

}
