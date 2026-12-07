package com.example.heritage.account.service;

import com.example.heritage.account.dto.InheritorProfileUpdateDTO;
import com.example.heritage.account.entity.InheritorField;
import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorFieldRepository;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.account.vo.InheritorProfileVO;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 传承人档案：本人查看与维护。
 *
 * <p>归属校验是隐式的——接口不接受档案 ID，只按当前登录者查自己的档案。
 * 这比"传 ID 再校验"更安全：不存在漏校验的路径。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InheritorProfileService {

    private final InheritorProfileRepository inheritorProfileRepository;
    private final InheritorFieldRepository inheritorFieldRepository;

    @Transactional(readOnly = true)
    public InheritorProfileVO mine() {
        InheritorProfile profile = inheritorProfileRepository
                .findByAccountId(SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "尚未提交传承人入驻申请"));
        return InheritorProfileVO.from(profile, loadFieldCodes(profile.getId()));
    }

    /**
     * 更新档案。
     *
     * <p>已通过的档案被修改后退回待审核——档案是前台展示的权威信息，
     * 允许"审完再改"等于审核形同虚设。退回时清空上一轮的审核痕迹，
     * 避免界面上出现"已通过 + 驳回意见"这种自相矛盾的状态。</p>
     */
    @Transactional
    public InheritorProfileVO update(InheritorProfileUpdateDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        InheritorProfile profile = inheritorProfileRepository.findByAccountId(accountId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "尚未提交传承人入驻申请"));

        boolean needReaudit = profile.getAuditStatus() == AuditStatus.PASSED;
        profile.setRealName(dto.realName().trim());
        profile.setGender(dto.gender());
        profile.setBirthDate(dto.birthDate());
        profile.setRegionCode(dto.regionCode());
        profile.setPracticeYears(dto.practiceYears());
        profile.setBio(dto.bio());
        profile.setHonors(dto.honors());
        profile.setStyleSchool(dto.styleSchool());
        if (dto.avatar() != null) {
            profile.setAvatar(dto.avatar());
        }
        if (needReaudit) {
            profile.setAuditStatus(AuditStatus.PENDING);
            profile.setReviewerId(null);
            profile.setReviewedAt(null);
            profile.setReviewComment(null);
            log.info("已通过的传承人档案被修改，退回待审核 profileId={}", profile.getId());
        }

        inheritorProfileRepository.save(profile);
        replaceFields(profile.getId(), dto.fieldCodes());
        return InheritorProfileVO.from(profile, dto.fieldCodes() == null
                ? loadFieldCodes(profile.getId())
                : cleanCodes(dto.fieldCodes()));
    }

    private List<String> loadFieldCodes(Long inheritorId) {
        return inheritorFieldRepository.findByInheritorId(inheritorId).stream()
                .map(InheritorField::getFieldCode)
                .toList();
    }

    private List<String> cleanCodes(List<String> codes) {
        return codes.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }

    private void replaceFields(Long inheritorId, List<String> fieldCodes) {
        if (fieldCodes == null) {
            return;
        }
        inheritorFieldRepository.deleteByInheritorId(inheritorId);
        List<InheritorField> newFields = cleanCodes(fieldCodes).stream()
                .map(code -> {
                    InheritorField field = new InheritorField();
                    field.setInheritorId(inheritorId);
                    field.setFieldCode(code);
                    return field;
                })
                .toList();
        inheritorFieldRepository.saveAll(newFields);
    }
}
