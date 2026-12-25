package br.com.jdbcpp.insert.interfaces;

import br.com.jdbcpp.dao.interfaces.InsertCategoryDAO;
import br.com.jdbcpp.dao.interfaces.InsertCategoryDAOImpl;
import br.com.jdbcpp.dao.interfaces.InsertUserDAO;
import br.com.jdbcpp.dao.interfaces.InsertUserDAOImpl;
import br.com.jdbcpp.dao.interfaces.SelectCategoryDAO;
import br.com.jdbcpp.dao.interfaces.SelectCategoryDAOImpl;
import br.com.jdbcpp.dao.interfaces.SelectUserDAO;
import br.com.jdbcpp.dao.interfaces.SelectUserDAOImpl;
import br.com.jdbcpp.dto.category.CategoryTypeEnum;
import br.com.jdbcpp.dto.category.insert.CategoryClassDTO;
import br.com.jdbcpp.dto.category.insert.CategoryClassDTOWithIgnoreProp;
import br.com.jdbcpp.dto.category.insert.CategoryDTO;
import br.com.jdbcpp.dto.category.insert.CategoryInputTypeCustomizeDTO;
import br.com.jdbcpp.dto.user.insert.UserInsertPKUUIDDTO;
import br.com.jdbcpp.exception.CustomSQLException;
import br.com.jdbcpp.util.DatabaseCapability;
import br.com.jdbcpp.util.faker.CustomFaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatNoException;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

abstract class InsertInterfaceTest {

    private static final CustomFaker customFaker = CustomFaker.getInstance();

    private InsertCategoryDAO insertCategoryDAO;
    private InsertUserDAO insertUserDAO;
    private SelectCategoryDAO selectCategoryDAO;
    private SelectUserDAO selectUserDAO;

    protected abstract List<DatabaseCapability> capabilities();

    protected boolean supportCapability(final DatabaseCapability capability) {
        return capabilities().contains(capability);
    }

    public abstract DataSource getDataSource() throws SQLException;

    @BeforeEach
    public void setUp() throws SQLException  {
        CustomFaker.getInstance().reseed();
        insertCategoryDAO = new InsertCategoryDAOImpl(getDataSource());
        insertUserDAO = new InsertUserDAOImpl(getDataSource());
        selectCategoryDAO = new SelectCategoryDAOImpl(getDataSource());
        selectUserDAO = new SelectUserDAOImpl(getDataSource());
    }

    @Test
    void insertFixData() throws SQLException {
        assertThatNoException().isThrownBy(() -> insertCategoryDAO.insertFixData());

        final var categories = selectCategoryDAO.selectAll();
        assertThat(categories.size()).isOne();
        final var category = categories.getFirst();
        assertThat(category.name()).isEqualTo("food");
        assertThat(category.createdAt()).isNotNull();
        assertThat(category.updatedAt()).isNotNull();

    }

    @Test
    void insertIntRowsAffected() throws SQLException {
        final var actual = insertCategoryDAO.insertFixDataRowsAffectedInt();
        assertThat(actual).isOne();

        final var categories = selectCategoryDAO.selectAll();
        assertThat(categories.size()).isOne();
        final var category = categories.getFirst();
        assertThat(category.name()).isEqualTo("mobília");
        assertThat(category.createdAt()).isNotNull();
        assertThat(category.updatedAt()).isNotNull();
    }

    @Test
    void insertIntegerRowsAffected() throws SQLException {
        final var actual = insertCategoryDAO.insertFixDataRowsAffectedInteger();
        assertThat(actual).isOne();

        final var categories = selectCategoryDAO.selectAll();
        assertThat(categories.size()).isOne();
        final var category = categories.getFirst();
        assertThat(category.name()).isEqualTo("cozinha");
        assertThat(category.createdAt()).isNotNull();
        assertThat(category.updatedAt()).isNotNull();
    }

    @Test
    void insertLongPrimitiveRowsAffected() throws SQLException {
        final var actual = insertCategoryDAO.insertFixDataRowsAffectedLongPrimitive();
        assertThat(actual).isOne();

        final var categories = selectCategoryDAO.selectAll();
        assertThat(categories.size()).isOne();
        final var category = categories.getFirst();
        assertThat(category.name()).isEqualTo("tecnologia");
        assertThat(category.createdAt()).isNotNull();
        assertThat(category.updatedAt()).isNotNull();
    }

    @Test
    void insertILongPrimitiveRowsAffected() throws SQLException {
        final var actual = insertCategoryDAO.insertFixDataRowsAffectedLongClass();
        assertThat(actual).isOne();

        final var categories = selectCategoryDAO.selectAll();
        assertThat(categories.size()).isOne();
        final var category = categories.getFirst();
        assertThat(category.name()).isEqualTo("casa");
        assertThat(category.createdAt()).isNotNull();
        assertThat(category.updatedAt()).isNotNull();
    }

    @Test
    void insertSimpleParamsReturnRecord() throws SQLException {
        final var name = customFaker.lorem().word();
        final var createdAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);
        final var updatedAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);

        final var actual = insertCategoryDAO.insertFixDataReturnRecord(name, createdAt, updatedAt);
        final var inserted = selectCategoryDAO.findById(actual);

        assertThat(inserted.name()).isEqualTo(name);
        assertThat(inserted.createdAt()).isNotNull();
        assertThat(inserted.updatedAt()).isNotNull();

    }

    @Test
    void insertSimpleParamsReturnRecordWithFullColumnMap() throws SQLException {
        final var name = customFaker.lorem().word();
        final var createdAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);
        final var updatedAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);

        final var actual = insertCategoryDAO.insertFixDataReturnIdWithFullColumnMap(name, createdAt, updatedAt);
        final var inserted = selectCategoryDAO.findById(actual);

        assertThat(inserted.name()).isEqualTo(name);
        assertThat(inserted.createdAt()).isNotNull();
        assertThat(inserted.updatedAt()).isNotNull();
    }

    @Test
    void insertEnumIntAndStringValues() throws SQLException {
        final var categoryEnum = customFaker.selection().oneOf(CategoryTypeEnum.class);

        insertCategoryDAO.insertInsertEnumToStringAndInt(categoryEnum, categoryEnum);
        final var categories = selectCategoryDAO.selectAllWithPriority();
        assertThat(categories.size()).isOne();
        final var category = categories.iterator().next();
        assertThat(category.getName()).isEqualTo(categoryEnum.name());
        assertThat(category.getPriority()).isEqualTo(categoryEnum.ordinal());
        assertThat(category.getCreatedAt()).isNotNull();
        assertThat(category.getUpdatedAt()).isNotNull();
    }

    @Test
    void insertEnumCustomMethod() throws SQLException{
        final var categoryEnum = customFaker.selection().oneOf(CategoryTypeEnum.class);

        insertCategoryDAO.insertInsertEnumCustomMethod(categoryEnum);
        final var categories = selectCategoryDAO.selectAll();
        assertThat(categories.size()).isOne();
        final var category = categories.getFirst();
        assertThat(category.name()).isEqualTo(categoryEnum.getEnumNameLowerCase());
        assertThat(category.createdAt()).isNotNull();
        assertThat(category.updatedAt()).isNotNull();
    }


    @Test
    void insertWithCustomTypeForInputMapping() throws SQLException {
        final var name = customFaker.lorem().word();
        final var priority = (long) customFaker.number().numberBetween(1, 100);

        insertCategoryDAO.insertWithCustomType(new CategoryInputTypeCustomizeDTO(name, priority));

        final var categories = selectCategoryDAO.selectAllWithPriority();
        assertThat(categories).hasSize(1);
        final var category = categories.iterator().next();
        assertThat(category.getName()).isEqualTo(name);
        assertThat(category.getPriority()).isEqualTo(priority);
        assertThat(category.getCreatedAt()).isNotNull();
        assertThat(category.getUpdatedAt()).isNotNull();
    }

    @Test
    void insertSimpleParamWithCustomTypeForInputMapping() throws SQLException {
        final var name = customFaker.lorem().word();
        final var priority = (long) customFaker.number().numberBetween(1, 100);

        insertCategoryDAO.insertSimpleWithCustomType(name, priority);

        final var categories = selectCategoryDAO.selectAllWithPriority();
        assertThat(categories).hasSize(1);
        final var category = categories.iterator().next();
        assertThat(category.getName()).isEqualTo(name);
        assertThat(category.getPriority()).isEqualTo(priority);
        assertThat(category.getCreatedAt()).isNotNull();
        assertThat(category.getUpdatedAt()).isNotNull();
    }

    @Test
    void insertClassParamsReturnRecord() throws SQLException {
        final var name = customFaker.lorem().word();
        final var createdAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);
        final var updatedAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);

        final var dto = new CategoryDTO(name, createdAt, updatedAt);
        final var actual = insertCategoryDAO.insertFixDataReturnIdByColumnName(dto);
        final var inserted = selectCategoryDAO.findById(actual);

        assertThat(inserted.name()).isEqualTo(name);
        assertThat(inserted.createdAt()).isNotNull();
        assertThat(inserted.updatedAt()).isNotNull();

    }

    @Test
    void insertClassParamsReturnClassGetter() throws SQLException {
        assumeTrue(supportCapability(DatabaseCapability.GENERATED_KEYS_BY_INDEX));
        final var name = customFaker.lorem().word();
        final var createdAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);
        final var updatedAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);

        final var dto = new CategoryClassDTO();
        dto.setName(name);
        dto.setCreatedAt(createdAt);
        dto.setUpdatedAt(updatedAt);
        final var actual = insertCategoryDAO.insertFixDataReturnIdByColumnIndex(dto);
        final var inserted = selectCategoryDAO.findOptionalById(actual);

        assertThat(inserted).isPresent()
                        .hasValueSatisfying(c ->{
                            assertThat(c.getName()).isEqualTo(name);
                            assertThat(c.getCreatedAt()).isNotNull();
                            assertThat(c.getUpdatedAt()).isNotNull();
                        });

    }

    @Test
    void insertClassParamsReturnClassGetterPG() throws SQLException {
        assumeTrue(supportCapability(DatabaseCapability.PG_TEST_CLASS_GETTER_INSERT));
        final var name = customFaker.lorem().word();
        final var createdAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);
        final var updatedAt = OffsetDateTime.ofInstant(customFaker.timeAndDate().past(), UTC);

        final var dto = new CategoryClassDTO();
        dto.setName(name);
        dto.setCreatedAt(createdAt);
        dto.setUpdatedAt(updatedAt);
        insertCategoryDAO.insertFixDataClassGetterPG(dto);
        final var inserted = selectCategoryDAO.selectAll();


        assertThat(inserted.size()).isOne();
        final var category = inserted.getFirst();
        assertThat(category.name()).isEqualTo(name);
        assertThat(category.createdAt()).isNotNull();
        assertThat(category.updatedAt()).isNotNull();
    }

    @Test
    void insertClassCustomMapping() {
        final var name = customFaker.lorem().word();
        final var dto = new CategoryClassDTOWithIgnoreProp(name);

        insertCategoryDAO.insertMappedFields(dto);

        final var inserted = selectCategoryDAO.selectAllClassIndex();
        assertThat(inserted.size()).isOne();
        final var category = inserted.getFirst();
        assertThat(category.getName()).isEqualTo(name);
        assertThat(category.getCreatedAt()).isNotNull();
        assertThat(category.getUpdatedAt()).isNotNull();
    }

    @Test
    void insertReturnUUIDWithoutMap() throws SQLException {
        assumeTrue(supportCapability(DatabaseCapability.RETURN_ID_UUID));

        final var userIdentifier = UUID.randomUUID();
        final var firstName = customFaker.name().firstName();
        final var lastName = customFaker.name().lastName();
        final var email = customFaker.internet().emailAddress();
        final var birthDate = customFaker.timeAndDate().birthday();

        final var dto = new UserInsertPKUUIDDTO(userIdentifier, firstName, lastName, email, birthDate);

        final var returnedId = insertUserDAO.insertReturnUUIDPK(dto);

        final var inserted = selectUserDAO.selectOptionalById(returnedId);

        assertThat(inserted).isPresent()
                            .hasValueSatisfying(u -> {
                                assertThat(u.getId()).isNotNull();
                                assertThat(u.getUserIdentifier()).isEqualTo(userIdentifier);
                                assertThat(u.getFirstName()).isEqualTo(firstName);
                                assertThat(u.getLastName()).isEqualTo(lastName);
                                assertThat(u.getEmail()).isEqualTo(email);
                                assertThat(u.getBirthDate()).isEqualTo(birthDate);
                                assertThat(u.getCreatedAt()).isNotNull();
                                assertThat(u.getUpdatedAt()).isNotNull();
                            });
    }

    @Test
    void insertMapUUID() throws SQLException {
        assumeTrue(supportCapability(DatabaseCapability.MAP_DIRECT_UUID));

        final var userIdentifier = UUID.randomUUID();
        final var firstName = customFaker.name().firstName();
        final var lastName = customFaker.name().lastName();
        final var email = customFaker.internet().emailAddress();
        final var birthDate = customFaker.timeAndDate().birthday();

        final var dto = new UserInsertPKUUIDDTO(userIdentifier, firstName, lastName, email, birthDate);

        insertUserDAO.insertSQLServer(dto);

        final var inserted = selectUserDAO.findAll().getFirst();

        assertThat(inserted.getId()).isNotNull();
        assertThat(inserted.getUserIdentifier()).isEqualTo(userIdentifier);
        assertThat(inserted.getFirstName()).isEqualTo(firstName);
        assertThat(inserted.getLastName()).isEqualTo(lastName);
        assertThat(inserted.getEmail()).isEqualTo(email);
        assertThat(inserted.getBirthDate()).isEqualTo(birthDate);
        assertThat(inserted.getCreatedAt()).isNotNull();
        assertThat(inserted.getUpdatedAt()).isNotNull();
    }

    @Test
    void insertMapUUIDMySQLOracle() throws SQLException {
        assumeTrue(supportCapability(DatabaseCapability.NEEDS_UUID_CAST));

        final var userIdentifier = UUID.randomUUID();
        final var firstName = customFaker.name().firstName();
        final var lastName = customFaker.name().lastName();
        final var email = customFaker.internet().emailAddress();
        final var birthDate = customFaker.timeAndDate().birthday();

        final var dto = new UserInsertPKUUIDDTO(userIdentifier, firstName, lastName, email, birthDate);

        final var id = insertUserDAO.insertReturnUUIDPKMySQLAndOracle(dto);

        final var inserted = selectUserDAO.selectOptionalByMappedId(id)
                .orElseThrow();

        assertThat(inserted.getId()).isNotNull();
        assertThat(inserted.getUserIdentifier()).isEqualTo(userIdentifier);
        assertThat(inserted.getFirstName()).isEqualTo(firstName);
        assertThat(inserted.getLastName()).isEqualTo(lastName);
        assertThat(inserted.getEmail()).isEqualTo(email);
        assertThat(inserted.getBirthDate()).isEqualTo(birthDate);
        assertThat(inserted.getCreatedAt()).isNotNull();
        assertThat(inserted.getUpdatedAt()).isNotNull();
    }

    @Test
    void insertWithStatementFactory() throws SQLException {
        final var name = customFaker.lorem().word();
        final var priority = customFaker.number().numberBetween(1, 100);

        insertCategoryDAO.insertWithFactory(name, priority);

        final var categories = selectCategoryDAO.selectAllWithPriority();
        assertThat(categories).hasSize(1);
        final var category = categories.iterator().next();
        assertThat(category.getName()).isEqualTo(name);
        assertThat(category.getPriority()).isEqualTo(priority);
        assertThat(category.getCreatedAt()).isNotNull();
        assertThat(category.getUpdatedAt()).isNotNull();
    }

    @Test
    void insertWithStatementFactoryRowsAffected() throws SQLException {
        final var name = customFaker.lorem().word();
        final var priority = customFaker.number().numberBetween(1, 100);

        final var rowsAffected = insertCategoryDAO.insertWithFactoryRowsAffected(name, priority);

        assertThat(rowsAffected).isOne();
        final var categories = selectCategoryDAO.selectAllWithPriority();
        assertThat(categories).hasSize(1);
        final var category = categories.iterator().next();
        assertThat(category.getName()).isEqualTo(name);
        assertThat(category.getPriority()).isEqualTo(priority);
    }

    @Test
    void insertWithStatementFactoryReturningGeneratedKey() throws SQLException {
        final var name = customFaker.lorem().word();
        final var priority = customFaker.number().numberBetween(1, 100);

        final var id = insertCategoryDAO.insertWithFactoryReturningId(name, priority);

        assertThat(id).isPositive();
        final var inserted = selectCategoryDAO.findById(id);
        assertThat(inserted.name()).isEqualTo(name);
        assertThat(inserted.createdAt()).isNotNull();
        assertThat(inserted.updatedAt()).isNotNull();
        final var categories = selectCategoryDAO.selectAllWithPriority();
        assertThat(categories).hasSize(1);
        assertThat(categories.iterator().next().getPriority()).isEqualTo(priority);
    }

    @Test
    void insertWithStatementFactoryPacksSqlException() {
        assertThatThrownBy(() -> insertCategoryDAO.insertWithFactoryPackedException("name"))
                .isInstanceOf(CustomSQLException.class)
                .hasCauseInstanceOf(SQLException.class);
    }

}
