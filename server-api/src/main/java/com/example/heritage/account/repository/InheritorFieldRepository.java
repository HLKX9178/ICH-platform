package com.example.heritage.account.repository;

import com.example.heritage.account.entity.InheritorField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * 传承人领域标签仓储。
 *
 * <p>标签用"整组替换"而非逐条增删：领域是多选项，前端提交的是最终态，
 * 逐条 diff 会在并发编辑时留下脏数据。</p>
 */
public interface InheritorFieldRepository extends JpaRepository<InheritorField, Long> {

    List<InheritorField> findByInheritorId(Long inheritorId);

    List<InheritorField> findByInheritorIdIn(Collection<Long> inheritorIds);

    /** 按领域码反查传承人，用于前台"苏绣/陶瓷"这类标签筛选 */
    List<InheritorField> findByFieldCode(String fieldCode);

    @Modifying
    @Query("delete from InheritorField f where f.inheritorId = :inheritorId")
    int deleteByInheritorId(@Param("inheritorId") Long inheritorId);
}
