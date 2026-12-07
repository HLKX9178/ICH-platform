package com.example.heritage.work.repository;

import com.example.heritage.work.entity.WorkImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkImageRepository extends JpaRepository<WorkImage, Long> {

    List<WorkImage> findByWorkIdOrderBySortOrderAscIdAsc(Long workId);

    void deleteByWorkId(Long workId);
}
