package com.example.heritage.heritage.service;

import com.example.heritage.common.enums.EnableStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.heritage.dto.CategorySaveDTO;
import com.example.heritage.heritage.entity.HeritageCategory;
import com.example.heritage.heritage.repository.HeritageCategoryRepository;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.heritage.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 门类管理。
 *
 * <p>门类不做物理删除优先策略：先要求停用，只有"下面一个项目都没有"时才允许删除。
 * 直接删会让历史项目指向不存在的分类，详情页只能显示空白。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final HeritageCategoryRepository categoryRepository;
    private final HeritageProjectRepository projectRepository;

    @Transactional(readOnly = true)
    public List<CategoryVO> list(boolean onlyEnabled) {
        List<HeritageCategory> entities = onlyEnabled
                ? categoryRepository.findByStatusOrderBySortOrderAscIdAsc(EnableStatus.ENABLED)
                : categoryRepository.findAllByOrderBySortOrderAscIdAsc();
        return entities.stream().map(CategoryVO::from).toList();
    }

    @Transactional
    public CategoryVO create(CategorySaveDTO dto) {
        String name = dto.name().trim();
        if (categoryRepository.existsByName(name)) {
            throw BizException.of(ErrorCode.DUPLICATE_DATA, "门类名称已存在");
        }
        HeritageCategory category = new HeritageCategory();
        apply(category, dto, name);
        categoryRepository.save(category);
        log.info("新增门类 id={} name={}", category.getId(), name);
        return CategoryVO.from(category);
    }

    @Transactional
    public CategoryVO update(Long id, CategorySaveDTO dto) {
        HeritageCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "门类不存在"));
        String name = dto.name().trim();
        if (categoryRepository.existsByNameAndIdNot(name, id)) {
            throw BizException.of(ErrorCode.DUPLICATE_DATA, "门类名称已存在");
        }
        apply(category, dto, name);
        return CategoryVO.from(category);
    }

    @Transactional
    public void changeStatus(Long id, EnableStatus status) {
        HeritageCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "门类不存在"));
        category.setStatus(status);
        log.info("门类 {} 状态变更为 {}", id, status);
    }

    @Transactional
    public void delete(Long id) {
        HeritageCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "门类不存在"));

        long projectCount = projectRepository.countByCategoryId(id);
        if (projectCount > 0) {
            throw BizException.of(ErrorCode.STATE_CONFLICT,
                    "该门类下还有 " + projectCount + " 个项目，请先转移或删除项目");
        }
        categoryRepository.delete(category);
        log.info("删除门类 id={} name={}", id, category.getName());
    }

    private void apply(HeritageCategory category, CategorySaveDTO dto, String name) {
        category.setName(name);
        category.setIcon(dto.icon());
        category.setDescription(dto.description());
        if (dto.sortOrder() != null) {
            category.setSortOrder(dto.sortOrder());
        }
        if (dto.status() != null) {
            category.setStatus(dto.status());
        }
    }
}
