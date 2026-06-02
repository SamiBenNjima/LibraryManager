package com.librarymanager.dao;

import java.util.List;
import java.util.Optional;

public interface IDao<T> {
    void save(T entity);
    Optional<T> findById(int id);
    List<T> findAll();
    void update(T entity);
    void delete(int id);
}
