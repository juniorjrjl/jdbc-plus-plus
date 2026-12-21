package br.com.jdbcpp.dao.interfaces;

import br.com.jdbcpp.api.DAO;
import br.com.jdbcpp.api.method.customize.FullColumnMap;
import br.com.jdbcpp.api.method.read.Query;
import br.com.jdbcpp.api.method.read.ResultBuildStrategy;
import br.com.jdbcpp.dto.category.select.CategoryCustomSetterClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryFilterClass;
import br.com.jdbcpp.dto.category.select.CategoryFilterMappedClass;
import br.com.jdbcpp.dto.category.select.CategoryFilterRecord;
import br.com.jdbcpp.dto.category.select.CategoryIndexedClassDTO;
import br.com.jdbcpp.dto.category.select.CategorySelectClassDTO;
import br.com.jdbcpp.dto.category.select.CategorySelectRecordDTO;
import br.com.jdbcpp.exception.CustomSQLException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.CONSTRUCTOR;
import static br.com.jdbcpp.api.method.read.ResultBuildStrategyType.SETTER;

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
