package com.leonidascineland.db;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Generic DAO / Repository interface demonstrating OOP Abstraction & Generics.
 */
public interface Repository<T, ID> {
    Optional<T> findById(ID id) throws SQLException;
    List<T> findAll() throws SQLException;
    ID save(T entity) throws SQLException;
    boolean deleteById(ID id) throws SQLException;
}
