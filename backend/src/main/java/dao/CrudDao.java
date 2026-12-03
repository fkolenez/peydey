package dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface CrudDao <T, ID>{
    T create(T entidade) throws SQLException;
    Optional<T> findById(ID id) throws SQLException;
    List<T> listAll() throws SQLException;
    boolean update(T entidade) throws SQLException;
    boolean delete(ID id) throws SQLException;
}
