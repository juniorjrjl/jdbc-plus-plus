package br.com.jdbcpp.select.interfaces;

import br.com.jdbcpp.dao.interfaces.InsertCategoryDAO;
import br.com.jdbcpp.dao.interfaces.InsertCategoryDAOImpl;
import br.com.jdbcpp.dao.interfaces.SelectCategoryGenerationDAO;
import br.com.jdbcpp.dao.interfaces.SelectCategoryGenerationDAOImpl;
import br.com.jdbcpp.dto.category.CategoryTypeEnum;
import br.com.jdbcpp.dto.category.select.CategoryBuilderClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryCustomSetterClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryFilterClass;
import br.com.jdbcpp.dto.category.select.CategoryFilterMappedClass;
import br.com.jdbcpp.dto.category.select.CategoryFilterRecord;
import br.com.jdbcpp.dto.category.select.CategoryIndexedClassDTO;
import br.com.jdbcpp.dto.category.select.CategorySelectClassDTO;
import br.com.jdbcpp.dto.category.select.CategorySelectRecordDTO;
import br.com.jdbcpp.dto.category.select.CategoryStaticFactoryClassDTO;
import br.com.jdbcpp.dto.category.select.CategoryStaticFactoryRecordDTO;
import br.com.jdbcpp.exception.CustomSQLException;
import br.com.jdbcpp.util.DatabaseCapability;
import br.com.jdbcpp.util.faker.CustomFaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

abstract class SelectInterfaceTest {

    private static final CustomFaker customFaker = CustomFaker.getInstance();

    private InsertCategoryDAO insertCategoryDAO;
    private SelectCategoryGenerationDAO selectCategoryDAO;

    protected abstract List<DatabaseCapability> capabilities();

    protected boolean supportCapability(final DatabaseCapability capability) {
        return capabilities().contains(capability);
    }

    public abstract DataSource getDataSource() throws SQLException;

    @BeforeEach
    public void setUp() throws SQLException {
        CustomFaker.getInstance().reseed();
        insertCategoryDAO = new InsertCategoryDAOImpl(getDataSource());
        selectCategoryDAO = new SelectCategoryGenerationDAOImpl(getDataSource());
    }

    @Test
    void selectSingleRecordById() throws SQLException {
        final var categoryType = CategoryTypeEnum.TECHNOLOGY;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findRecordById(id);

        assertRecord(actual, categoryType);
    }

    @Test
    void selectSingleRecordByName() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findRecordByName(categoryType.name());

        assertRecord(actual, categoryType);
    }

    @Test
    void selectSingleClassByName() throws SQLException {
        final var categoryType = CategoryTypeEnum.ELECTRONIC;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findClassByName(categoryType.name());

        assertClass(actual, categoryType);
    }

    @Test
    void selectRecordByNameAndIdWithDifferentSqlOrder() throws SQLException {
        final var categoryType = CategoryTypeEnum.FURNITURE;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findRecordByNameAndId(categoryType.name(), id);

        assertRecord(actual, categoryType);
    }

    @Test
    void selectClassByIdAndNameWithDifferentSqlOrder() throws SQLException {
        final var categoryType = CategoryTypeEnum.TECHNOLOGY;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findClassByIdAndName(id, categoryType.name());

        assertClass(actual, categoryType);
    }

    @Test
    void selectRecordByWrapperIdAndName() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findRecordByWrapperIdAndName(id, categoryType.name());

        assertRecord(actual, categoryType);
    }

    @Test
    void selectRecordByClassFilter() throws SQLException {
        final var categoryType = CategoryTypeEnum.ELECTRONIC;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findRecordByClassFilter(
                new CategoryFilterClass(id, categoryType.name())
        );

        assertRecord(actual, categoryType);
    }

    @Test
    void selectOptionalClassByRecordFilter() throws SQLException {
        final var categoryType = CategoryTypeEnum.FURNITURE;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findOptionalClassByRecordFilter(
                new CategoryFilterRecord(categoryType.name(), id)
        );

        assertThat(actual).isPresent()
                .hasValueSatisfying(category -> assertClass(category, categoryType));
    }

    @Test
    void selectRecordsByRecordFilter() throws SQLException {
        final var categoryType = CategoryTypeEnum.TECHNOLOGY;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findRecordsByRecordFilter(
                new CategoryFilterRecord(categoryType.name(), id)
        );

        assertThat(actual).hasSize(1);
        assertRecord(actual.getFirst(), categoryType);
    }

    @Test
    void selectNameById() throws SQLException {
        final var categoryType = CategoryTypeEnum.TECHNOLOGY;
        final var id = insertCategory(categoryType);

        assertThat(selectCategoryDAO.findNameById(id)).isEqualTo(categoryType.name());
        assertThat(selectCategoryDAO.findNameById(id + 1)).isNull();
    }

    @Test
    void selectOptionalNameById() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        final var id = insertCategory(categoryType);

        assertThat(selectCategoryDAO.findOptionalNameById(id)).contains(categoryType.name());
        assertThat(selectCategoryDAO.findOptionalNameById(id + 1)).isEmpty();
    }

    @Test
    void selectAllNames() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.HEALTH;
        insertCategory(firstType);
        insertCategory(secondType);

        assertThat(selectCategoryDAO.findAllNames())
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void countAllCategories() throws SQLException {
        assertThat(selectCategoryDAO.countAllCategories()).isZero();

        insertCategory(CategoryTypeEnum.ELECTRONIC);

        assertThat(selectCategoryDAO.countAllCategories()).isOne();
    }

    @Test
    void selectOptionalRecordById() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findOptionalRecordById(id);

        assertThat(actual).isPresent()
                .hasValueSatisfying(category -> assertRecord(category, categoryType));
    }

    @Test
    void selectOptionalRecordByIdNotFound() throws SQLException {
        final var categoryType = CategoryTypeEnum.TECHNOLOGY;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findOptionalRecordById(id + 1);

        assertThat(actual).isEmpty();
    }

    @Test
    void selectOptionalClassByName() throws SQLException {
        final var categoryType = CategoryTypeEnum.ELECTRONIC;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findOptionalClassByName(categoryType.name());

        assertThat(actual).isPresent()
                .hasValueSatisfying(category -> assertClass(category, categoryType));
    }

    @Test
    void selectOptionalClassByNameNotFound() throws SQLException {
        insertCategory(CategoryTypeEnum.FURNITURE);

        final var actual = selectCategoryDAO.findOptionalClassByName(customFaker.lorem().word());

        assertThat(actual).isEmpty();
    }

    @Test
    void selectAllRecords() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.HEALTH;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllRecords();

        assertThat(actual).isInstanceOf(ArrayList.class);
        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectRecordDTO::name)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectAllClasses() throws SQLException {
        final var firstType = CategoryTypeEnum.ELECTRONIC;
        final var secondType = CategoryTypeEnum.FURNITURE;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllClasses();

        assertThat(actual).isInstanceOf(ArrayList.class);
        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectClassDTO::getName)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectAllRecordsEmpty() throws SQLException {
        assertThat(selectCategoryDAO.findAllRecords()).isEmpty();
    }

    @Test
    void selectAllClassesEmpty() throws SQLException {
        assertThat(selectCategoryDAO.findAllClasses()).isEmpty();
    }

    @Test
    void selectAllRecordsAsSet() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.ELECTRONIC;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllRecordsAsSet();

        assertThat(actual).isInstanceOf(HashSet.class);
        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectRecordDTO::name)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectAllClassesAsLinkedList() throws SQLException {
        final var firstType = CategoryTypeEnum.HEALTH;
        final var secondType = CategoryTypeEnum.FURNITURE;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllClassesAsLinkedList();

        assertThat(actual).isInstanceOf(LinkedList.class);
        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectClassDTO::getName)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectAllRecordsAsLinkedHashSet() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.FURNITURE;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllRecordsAsLinkedHashSet();

        assertThat(actual).isInstanceOf(LinkedHashSet.class);
        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectRecordDTO::name)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectRecordsByPriority() throws SQLException {
        final var expectedType = CategoryTypeEnum.HEALTH;
        final var otherType = CategoryTypeEnum.FURNITURE;
        insertCategory(expectedType);
        insertCategory(otherType);

        final var actual = selectCategoryDAO.findRecordsByPriority(expectedType.ordinal());

        assertThat(actual).hasSize(1);
        assertRecord(actual.getFirst(), expectedType);
    }

    @Test
    void selectRecordsByPriorityNotFound() throws SQLException {
        insertCategory(CategoryTypeEnum.TECHNOLOGY);

        final var actual = selectCategoryDAO.findRecordsByPriority(999L);

        assertThat(actual).isEmpty();
    }

    @Test
    void selectRecordByMappedClassFilter() throws SQLException {
        final var categoryType = CategoryTypeEnum.ELECTRONIC;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findRecordByMappedClassFilter(
                new CategoryFilterMappedClass(id, categoryType.name(), "ignored-value")
        );

        assertRecord(actual, categoryType);
    }

    @Test
    void selectAllClassesWithColumnMapRange() throws SQLException {
        final var firstType = CategoryTypeEnum.ELECTRONIC;
        final var secondType = CategoryTypeEnum.FURNITURE;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllClassesWithColumnMapRange();

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectClassDTO::getName)
                .containsExactlyInAnyOrder(
                        firstType.name().toLowerCase(Locale.ROOT),
                        secondType.name().toLowerCase(Locale.ROOT)
                );
        assertThat(actual).allSatisfy(category -> {
            assertThat(category.getId()).isPositive();
            assertThat(category.getPriority()).isNotNull();
            assertThat(category.getCreatedAt()).isNotNull();
            assertThat(category.getUpdatedAt()).isNotNull();
        });
    }

    @Test
    void selectAllRecordsWithColumnMapRange() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.HEALTH;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllRecordsWithColumnMapRange();

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectRecordDTO::name)
                .containsExactlyInAnyOrder(
                        firstType.name().toLowerCase(Locale.ROOT),
                        secondType.name().toLowerCase(Locale.ROOT)
                );
        assertThat(actual).allSatisfy(record -> {
            assertThat(record.id()).isPositive();
            assertThat(record.priority()).isNotNull();
            assertThat(record.createdAt()).isNotNull();
            assertThat(record.updatedAt()).isNotNull();
        });
    }

    @Test
    void selectClassUsingFullColumnMap() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findClassByNameWithFullColumnMap(categoryType.name());

        assertClass(actual, categoryType);
    }

    @Test
    void selectOptionalClassUsingFullColumnMap() throws SQLException {
        final var categoryType = CategoryTypeEnum.ELECTRONIC;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findOptionalClassByNameWithFullColumnMap(categoryType.name());

        assertThat(actual).isPresent()
                .hasValueSatisfying(category -> assertClass(category, categoryType));
    }

    @Test
    void selectAllClassesUsingFullColumnMap() throws SQLException {
        final var firstType = CategoryTypeEnum.ELECTRONIC;
        final var secondType = CategoryTypeEnum.FURNITURE;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllClassesWithFullColumnMap();

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectClassDTO::getName)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectClassUsingResultSetIndex() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findIndexedClassByName(categoryType.name());

        assertIndexedClass(actual, categoryType);
    }

    @Test
    void selectClassUsingCustomSetter() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findCustomSetterClassByName(categoryType.name());

        assertCustomSetterClass(actual, categoryType);
    }

    @Test
    void selectClassUsingCustomType() throws SQLException {
        final var categoryType = CategoryTypeEnum.TECHNOLOGY;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findCustomTypeClassByName(categoryType.name());

        assertThat(actual).isNotNull();
        assertThat(actual.getId()).isEqualTo(String.valueOf(id));
        assertThat(actual.getName()).isEqualTo(categoryType.name());
        assertThat(actual.getPriority()).isEqualTo((long) categoryType.ordinal());
        assertThat(actual.getCreatedAt()).isNotNull();
        assertThat(actual.getUpdatedAt()).isNotNull();
    }

    @Test
    void selectRecordUsingCustomType() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findCustomTypeRecordByName(categoryType.name());

        assertThat(actual).isNotNull();
        assertThat(actual.id()).isEqualTo(String.valueOf(id));
        assertThat(actual.name()).isEqualTo(categoryType.name());
        assertThat(actual.priority()).isEqualTo((long) categoryType.ordinal());
        assertThat(actual.createdAt()).isNotNull();
        assertThat(actual.updatedAt()).isNotNull();
    }

    @Test
    void selectClassUsingBuilder() throws SQLException {
        final var categoryType = CategoryTypeEnum.TECHNOLOGY;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findClassByNameWithBuilder(categoryType.name());

        assertBuilderClass(actual, categoryType);
        assertThat(actual.getId()).isEqualTo(id);
        assertThat(selectCategoryDAO.findClassByNameWithBuilder(categoryType.name() + "-missing"))
                .isNull();
    }

    @Test
    void selectOptionalClassUsingBuilder() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findOptionalClassByNameWithBuilder(categoryType.name());

        assertThat(actual).isPresent()
                .hasValueSatisfying(category -> assertBuilderClass(category, categoryType));
        assertThat(selectCategoryDAO.findOptionalClassByNameWithBuilder(categoryType.name() + "-missing"))
                .isEmpty();
    }

    @Test
    void selectAllClassesUsingBuilder() throws SQLException {
        final var firstType = CategoryTypeEnum.ELECTRONIC;
        final var secondType = CategoryTypeEnum.FURNITURE;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllClassesWithBuilder();

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategoryBuilderClassDTO::getName)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
        assertThat(actual).allSatisfy(category -> {
            assertThat(category.getId()).isPositive();
            assertThat(category.getPriority()).isNotNull();
            assertThat(category.getCreatedAt()).isNotNull();
            assertThat(category.getUpdatedAt()).isNotNull();
        });
    }

    @Test
    void selectClassUsingCustomBuilderConfiguration() throws SQLException {
        final var categoryType = CategoryTypeEnum.FURNITURE;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findClassByNameWithCustomBuilder(categoryType.name());

        assertThat(actual).isNotNull();
        assertThat(actual.getId()).isEqualTo(id);
        assertThat(actual.getName()).isEqualTo(categoryType.name());
        assertThat(actual.getPriority()).isEqualTo((long) categoryType.ordinal());
        assertThat(actual.getCreatedAt()).isNotNull();
        assertThat(actual.getUpdatedAt()).isNotNull();
        assertThat(actual.getIgnored()).isEqualTo("not-mapped");
    }

    @Test
    void selectClassUsingBuilderFieldPropStrategyOptions() throws SQLException {
        final var categoryType = CategoryTypeEnum.FURNITURE;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findClassByNameWithBuilderFeatures(categoryType.name());

        assertThat(actual).isNotNull();
        assertThat(actual.getId()).isEqualTo(id);
        assertThat(actual.getName()).isEqualTo(categoryType.name());
        assertThat(actual.getPriorityText()).isEqualTo(String.valueOf(categoryType.ordinal()));
        assertThat(actual.getCreatedAt()).isNotNull();
        assertThat(actual.getUpdatedAt()).isNotNull();
        assertThat(actual.getInternalState()).isEqualTo("builder-internal");
    }

    @Test
    void selectAllClassesUsingBuilderAndColumnMapRange() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.HEALTH;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllClassesWithBuilderAndColumnMapRange();

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategoryBuilderClassDTO::getName)
                .containsExactlyInAnyOrder(
                        firstType.name().toLowerCase(Locale.ROOT),
                        secondType.name().toLowerCase(Locale.ROOT)
                );
        assertThat(actual).allSatisfy(category -> {
            assertThat(category.getId()).isPositive();
            assertThat(category.getPriority()).isNotNull();
            assertThat(category.getCreatedAt()).isNotNull();
            assertThat(category.getUpdatedAt()).isNotNull();
        });
    }

    @Test
    void selectClassUsingStaticFactory() throws SQLException {
        final var categoryType = CategoryTypeEnum.TECHNOLOGY;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findClassByNameWithStaticFactory(categoryType.name());

        assertStaticFactoryClass(actual, categoryType);
        assertThat(actual.getId()).isEqualTo(id);
        assertThat(selectCategoryDAO.findClassByNameWithStaticFactory(categoryType.name() + "-missing"))
                .isNull();
    }

    @Test
    void selectOptionalRecordUsingStaticFactory() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findOptionalRecordByNameWithStaticFactory(categoryType.name());

        assertThat(actual).isPresent()
                .hasValueSatisfying(record -> assertStaticFactoryRecord(record, categoryType));
        assertThat(selectCategoryDAO.findOptionalRecordByNameWithStaticFactory(categoryType.name() + "-missing"))
                .isEmpty();
    }

    @Test
    void selectAllClassesUsingStaticFactory() throws SQLException {
        final var firstType = CategoryTypeEnum.ELECTRONIC;
        final var secondType = CategoryTypeEnum.FURNITURE;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllClassesWithStaticFactory();

        assertThat(actual).isInstanceOf(LinkedList.class);
        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategoryStaticFactoryClassDTO::getName)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
        assertThat(actual).allSatisfy(category -> {
            assertThat(category.getId()).isPositive();
            assertThat(category.getPriority()).isNotNull();
            assertThat(category.getCreatedAt()).isNotNull();
            assertThat(category.getUpdatedAt()).isNotNull();
        });
    }

    @Test
    void selectRecordUsingStaticFactoryAndCustomType() throws SQLException {
        final var categoryType = CategoryTypeEnum.ELECTRONIC;
        final var id = insertCategory(categoryType);

        final var actual = selectCategoryDAO.findCustomTypeRecordByNameWithStaticFactory(categoryType.name());

        assertThat(actual).isNotNull();
        assertThat(actual.id()).isEqualTo(String.valueOf(id));
        assertThat(actual.name()).isEqualTo(categoryType.name());
        assertThat(actual.priority()).isEqualTo((long) categoryType.ordinal());
        assertThat(actual.createdAt()).isNotNull();
        assertThat(actual.updatedAt()).isNotNull();
    }

    @Test
    void selectAllRecordsUsingStaticFactoryAndColumnMapRange() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.HEALTH;
        insertCategory(firstType);
        insertCategory(secondType);

        final var actual = selectCategoryDAO.findAllRecordsWithStaticFactoryAndColumnMapRange();

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategoryStaticFactoryRecordDTO::name)
                .containsExactlyInAnyOrder(
                        firstType.name().toLowerCase(Locale.ROOT),
                        secondType.name().toLowerCase(Locale.ROOT)
                );
        assertThat(actual).allSatisfy(record -> {
            assertThat(record.id()).isPositive();
            assertThat(record.priority()).isNotNull();
            assertThat(record.createdAt()).isNotNull();
            assertThat(record.updatedAt()).isNotNull();
        });
    }

    @Test
    void selectWithPackedException() {
        assertThatThrownBy(() -> selectCategoryDAO.findRecordsWithPackedException())
                .isInstanceOf(CustomSQLException.class)
                .hasCauseInstanceOf(SQLException.class);
    }

    @Test
    void selectRecordsByIdsList() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.HEALTH;
        final var firstId = insertCategory(firstType);
        final var secondId = insertCategory(secondType);
        insertCategory(CategoryTypeEnum.FURNITURE);

        final var actual = selectCategoryDAO.findRecordsByIdsList(List.of(firstId, secondId));

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectRecordDTO::name)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectRecordsByIdsSet() throws SQLException {
        final var firstType = CategoryTypeEnum.ELECTRONIC;
        final var secondType = CategoryTypeEnum.FURNITURE;
        final var firstId = insertCategory(firstType);
        final var secondId = insertCategory(secondType);
        insertCategory(CategoryTypeEnum.TECHNOLOGY);

        final var actual = selectCategoryDAO.findRecordsByIdsSet(Set.of(firstId, secondId));

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectRecordDTO::name)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectRecordsByIdsArray() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.FURNITURE;
        final var firstId = insertCategory(firstType);
        final var secondId = insertCategory(secondType);
        insertCategory(CategoryTypeEnum.ELECTRONIC);

        final var actual = selectCategoryDAO.findRecordsByIdsArray(new Long[]{firstId, secondId});

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectRecordDTO::name)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    @Test
    void selectRecordByNameWithStatementFactory() throws SQLException {
        final var categoryType = CategoryTypeEnum.HEALTH;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findRecordByNameWithFactory(categoryType.name());

        assertRecord(actual, categoryType);
        assertThat(selectCategoryDAO.findRecordByNameWithFactory(categoryType.name() + "-missing"))
                .isNull();
    }

    @Test
    void selectRecordByNameAndOptionalPriorityWithStatementFactory() throws SQLException {
        final var categoryType = CategoryTypeEnum.ELECTRONIC;
        final var id = insertCategory(categoryType);

        final var filtered = selectCategoryDAO.findRecordByNameAndOptionalPriority(
                categoryType.name(),
                categoryType.ordinal(),
                true
        );
        assertRecord(filtered, categoryType);
        assertThat(filtered.id()).isEqualTo(id);

        assertThat(selectCategoryDAO.findRecordByNameAndOptionalPriority(
                categoryType.name(),
                categoryType.ordinal() + 1,
                true
        )).isNull();

        final var unfiltered = selectCategoryDAO.findRecordByNameAndOptionalPriority(
                categoryType.name(),
                categoryType.ordinal() + 1,
                false
        );
        assertRecord(unfiltered, categoryType);
    }

    @Test
    void selectOptionalClassByNameWithStatementFactoryAndFullColumnMap() throws SQLException {
        final var categoryType = CategoryTypeEnum.FURNITURE;
        insertCategory(categoryType);

        final var actual = selectCategoryDAO.findOptionalClassByNameWithFactory(categoryType.name());

        assertThat(actual).isPresent()
                .hasValueSatisfying(category -> assertClass(category, categoryType));
        assertThat(selectCategoryDAO.findOptionalClassByNameWithFactory(categoryType.name() + "-missing"))
                .isEmpty();
    }

    @Test
    void selectRecordsByIdsWithStatementFactory() throws SQLException {
        final var firstType = CategoryTypeEnum.TECHNOLOGY;
        final var secondType = CategoryTypeEnum.HEALTH;
        final var firstId = insertCategory(firstType);
        final var secondId = insertCategory(secondType);
        insertCategory(CategoryTypeEnum.FURNITURE);

        final var actual = selectCategoryDAO.findRecordsByIdsWithFactory(List.of(firstId, secondId));

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .extracting(CategorySelectRecordDTO::name)
                .containsExactlyInAnyOrder(firstType.name(), secondType.name());
    }

    private long insertCategory(final CategoryTypeEnum categoryType) throws SQLException {
        insertCategoryDAO.insertInsertEnumToStringAndInt(categoryType, categoryType);
        return selectCategoryDAO.findRecordByName(categoryType.name()).id();
    }

    private static void assertRecord(final CategorySelectRecordDTO actual,
                                     final CategoryTypeEnum expected) {
        assertThat(actual).isNotNull();
        assertThat(actual.id()).isPositive();
        assertThat(actual.name()).isEqualTo(expected.name());
        assertThat(actual.priority()).isEqualTo((long) expected.ordinal());
        assertThat(actual.createdAt()).isNotNull();
        assertThat(actual.updatedAt()).isNotNull();
    }

    private static void assertClass(final CategorySelectClassDTO actual,
                                    final CategoryTypeEnum expected) {
        assertThat(actual).isNotNull();
        assertThat(actual.getId()).isPositive();
        assertThat(actual.getName()).isEqualTo(expected.name());
        assertThat(actual.getPriority()).isEqualTo((long) expected.ordinal());
        assertThat(actual.getCreatedAt()).isNotNull();
        assertThat(actual.getUpdatedAt()).isNotNull();
    }

    private static void assertIndexedClass(final CategoryIndexedClassDTO actual,
                                           final CategoryTypeEnum expected) {
        assertThat(actual).isNotNull();
        assertThat(actual.getId()).isPositive();
        assertThat(actual.getName()).isEqualTo(expected.name());
        assertThat(actual.getPriority()).isEqualTo((long) expected.ordinal());
        assertThat(actual.getCreatedAt()).isNotNull();
        assertThat(actual.getUpdatedAt()).isNotNull();
    }

    private static void assertCustomSetterClass(final CategoryCustomSetterClassDTO actual,
                                                final CategoryTypeEnum expected) {
        assertThat(actual).isNotNull();
        assertThat(actual.getId()).isPositive();
        assertThat(actual.getName()).isEqualTo(expected.name());
        assertThat(actual.getPriority()).isEqualTo((long) expected.ordinal());
        assertThat(actual.getCreatedAt()).isNotNull();
        assertThat(actual.getUpdatedAt()).isNotNull();
    }

    private static void assertBuilderClass(final CategoryBuilderClassDTO actual,
                                           final CategoryTypeEnum expected) {
        assertThat(actual).isNotNull();
        assertThat(actual.getId()).isPositive();
        assertThat(actual.getName()).isEqualTo(expected.name());
        assertThat(actual.getPriority()).isEqualTo((long) expected.ordinal());
        assertThat(actual.getCreatedAt()).isNotNull();
        assertThat(actual.getUpdatedAt()).isNotNull();
    }

    private static void assertStaticFactoryClass(final CategoryStaticFactoryClassDTO actual,
                                                 final CategoryTypeEnum expected) {
        assertThat(actual).isNotNull();
        assertThat(actual.getId()).isPositive();
        assertThat(actual.getName()).isEqualTo(expected.name());
        assertThat(actual.getPriority()).isEqualTo((long) expected.ordinal());
        assertThat(actual.getCreatedAt()).isNotNull();
        assertThat(actual.getUpdatedAt()).isNotNull();
    }

    private static void assertStaticFactoryRecord(final CategoryStaticFactoryRecordDTO actual,
                                                  final CategoryTypeEnum expected) {
        assertThat(actual).isNotNull();
        assertThat(actual.id()).isPositive();
        assertThat(actual.name()).isEqualTo(expected.name());
        assertThat(actual.priority()).isEqualTo((long) expected.ordinal());
        assertThat(actual.createdAt()).isNotNull();
        assertThat(actual.updatedAt()).isNotNull();
    }

}
