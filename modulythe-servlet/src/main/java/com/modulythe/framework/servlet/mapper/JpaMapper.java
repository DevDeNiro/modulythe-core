package com.modulythe.framework.servlet.mapper;

public interface JpaMapper<D, E> {
    E mapToEntity(D domain);
    D mapToDomain(E entity);
}