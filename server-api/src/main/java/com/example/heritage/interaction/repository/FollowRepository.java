package com.example.heritage.interaction.repository;

import com.example.heritage.interaction.entity.Follow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FollowRepository extends JpaRepository<Follow, Long> {

    Optional<Follow> findByAccountIdAndInheritorId(Long accountId, Long inheritorId);

    Page<Follow> findByAccountIdOrderByIdDesc(Long accountId, Pageable pageable);

    long countByInheritorId(Long inheritorId);

    /** 传承人列表的批量粉丝数 */
    @Query(value = """
            select inheritor_id, count(*)
            from follow
            where inheritor_id in (:ids)
            group by inheritor_id
            """, nativeQuery = true)
    List<Object[]> countGroupByInheritorIds(@Param("ids") Collection<Long> ids);
}
