package br.com.jdbcpp.dao.interfaces;

import br.com.jdbcpp.api.DAO;
import br.com.jdbcpp.api.dynamic.DynamicQuery;
import br.com.jdbcpp.api.method.write.Command;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import static br.com.jdbcpp.api.method.write.CommandType.DELETE;

@DAO
public interface DeleteCategoryDAO {

    @Command(value = "DELETE from categories", commandType = DELETE)
    void deleteFixData() throws SQLException;

    @Command(value = """
            DELETE from categories
            """, returnRowsAffected = true, commandType = DELETE)
    int deleteFixDataRowsAffectedInt() throws SQLException;

    @Command(value = """
            DELETE from categories
            """, returnRowsAffected = true, commandType = DELETE)
    Integer deleteFixDataRowsAffectedInteger() throws SQLException;

    @Command(value = """
            DELETE from categories
            """, returnRowsAffected = true, commandType = DELETE)
    long deleteFixDataRowsAffectedLongPrimitive() throws SQLException;

    @Command(value = """
            DELETE from categories
            """, returnRowsAffected = true, commandType = DELETE)
    Long deleteFixDataRowsAffectedLongClass() throws SQLException;

    @Command(value = "DELETE from categories where id = :id:")
    void deleteById(final Long id) throws SQLException;

    @Command(value = "DELETE from categories where id in :id++:")
    void deleteByIdsList(final List<Long> id) throws SQLException;

    @Command(value = "DELETE from categories where id in :id++:")
    void deleteByIdsSet(final Set<Long> id) throws SQLException;

    @Command(value = "DELETE from categories where id in :id++:")
    void deleteByIdsArray(final Long[] id) throws SQLException;

    @Command(statementFactory = "buildDeleteWithFactory", commandType = DELETE, returnRowsAffected = true)
    int deleteWithFactory(final List<Long> ids) throws SQLException;

    default PreparedStatement buildDeleteWithFactory(final List<Long> ids,
                                                     final Connection connection) throws SQLException {
        final var built = DynamicQuery.create("DELETE from categories")
                .append(
                        " WHERE id IN :ids++:",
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

}
