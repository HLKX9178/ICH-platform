package com.example.heritage.work.repository;

import com.example.heritage.work.entity.WorkHotspot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkHotspotRepository extends JpaRepository<WorkHotspot, Long> {

    List<WorkHotspot> findByWorkIdOrderBySortOrderAscIdAsc(Long workId);

    void deleteByWorkId(Long workId);
}
