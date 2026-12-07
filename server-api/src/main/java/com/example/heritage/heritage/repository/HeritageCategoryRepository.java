package com.example.heritage.heritage.repository;

import com.example.heritage.common.enums.EnableStatus;
import com.example.heritage.heritage.entity.HeritageCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 非遗门类仓储。门类数量固定（十几个），一律全量查，不分页。
 */
public interface HeritageCategoryRepository extends JpaRepository<HeritageCategory, Long> {

    List<HeritageCategory> findAllByOrderBySortOrderAscIdAsc();

    List<HeritageCategory> findByStatusOrderBySortOrderAscIdAsc(EnableStatus status);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
