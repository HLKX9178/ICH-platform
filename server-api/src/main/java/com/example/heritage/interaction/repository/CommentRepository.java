package com.example.heritage.interaction.repository;

import com.example.heritage.interaction.entity.Comment;
import com.example.heritage.interaction.enums.BusinessType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * 评论查询。
 *
 * <p>前台三条固定条件（对象类型 + 对象 ID + 未违规）写成方法名派生查询；
 * 后台的组合筛选条件不固定，交给 {@link JpaSpecificationExecutor}。</p>
 */
public interface CommentRepository extends JpaRepository<Comment, Long>, JpaSpecificationExecutor<Comment> {

    Page<Comment> findByBusinessTypeAndBusinessIdAndViolationFalseOrderByIdDesc(BusinessType businessType,
                                                                               Long businessId, Pageable pageable);

    Page<Comment> findByAccountIdOrderByIdDesc(Long accountId, Pageable pageable);

    long countByBusinessTypeAndBusinessIdAndViolationFalse(BusinessType businessType, Long businessId);

    /** 前台批量评论数：违规的不计入 */
    @Query(value = """
            select business_id, count(*)
            from comment
            where business_type = :type and business_id in (:ids) and violation = false
            group by business_id
            """, nativeQuery = true)
    List<Object[]> countGroupByBusinessIds(@Param("type") String type, @Param("ids") Collection<Long> ids);
}
