package com.example.heritage.account.service;

import com.example.heritage.account.dto.ChangePasswordDTO;
import com.example.heritage.account.dto.InheritorRegisterDTO;
import com.example.heritage.account.dto.ProfileUpdateDTO;
import com.example.heritage.account.dto.RegisterDTO;
import com.example.heritage.account.entity.Account;
import com.example.heritage.account.entity.InheritorField;
import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.entity.UserProfile;
import com.example.heritage.account.enums.AccountRole;
import com.example.heritage.account.enums.AccountStatus;
import com.example.heritage.account.repository.AccountRepository;
import com.example.heritage.account.repository.InheritorFieldRepository;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.account.repository.UserProfileRepository;
import com.example.heritage.account.vo.ProfileVO;
import com.example.heritage.account.vo.RegisterVO;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 账号自我管理：注册、资料、改密。
 *
 * <p>与 {@link AuthService} 的分工：AuthService 只管"证明你是谁"，
 * 这里管"你对自己账号能做什么"。两者都碰 account 表，但事务边界分开，
 * 将来加短信验证码之类的登录增强不会牵连资料修改。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final InheritorFieldRepository inheritorFieldRepository;
    private final AccountTokenService accountTokenService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public RegisterVO register(RegisterDTO dto) {
        Account account = createAccount(dto.username(), dto.password(), AccountRole.USER);

        UserProfile profile = new UserProfile();
        profile.setAccountId(account.getId());
        profile.setNickname(dto.nickname() == null || dto.nickname().isBlank()
                ? dto.username() : dto.nickname().trim());
        userProfileRepository.save(profile);

        log.info("普通用户注册成功 accountId={}", account.getId());
        return RegisterVO.of(account, null);
    }

    @Transactional
    public RegisterVO registerInheritor(InheritorRegisterDTO dto) {
        Account account = createAccount(dto.username(), dto.password(), AccountRole.INHERITOR);

        InheritorProfile profile = new InheritorProfile();
        profile.setAccountId(account.getId());
        profile.setRealName(dto.realName().trim());
        profile.setGender(dto.gender());
        profile.setBirthDate(dto.birthDate());
        profile.setRegionCode(dto.regionCode());
        profile.setPracticeYears(dto.practiceYears());
        profile.setBio(dto.bio());
        profile.setAuditStatus(AuditStatus.PENDING);
        inheritorProfileRepository.save(profile);
        replaceFields(profile.getId(), dto.fieldCodes());

        log.info("传承人入驻申请已提交 accountId={} profileId={}", account.getId(), profile.getId());
        return RegisterVO.of(account, AuditStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public ProfileVO myProfile() {
        return ProfileVO.from(userProfileRepository.findByAccountId(SecurityUtils.currentAccountId()).orElse(null));
    }

    @Transactional
    public ProfileVO updateProfile(ProfileUpdateDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        UserProfile profile = userProfileRepository.findByAccountId(accountId).orElseGet(() -> {
            // 传承人注册时不建 user_profile，第一次改资料时补上
            UserProfile created = new UserProfile();
            created.setAccountId(accountId);
            return created;
        });

        if (dto.nickname() != null) {
            profile.setNickname(dto.nickname().trim());
        }
        if (dto.avatar() != null) {
            profile.setAvatar(dto.avatar());
        }
        if (dto.phone() != null) {
            profile.setPhone(dto.phone());
        }
        if (dto.email() != null) {
            profile.setEmail(dto.email());
        }
        if (dto.gender() != null) {
            profile.setGender(dto.gender());
        }
        if (dto.regionCode() != null) {
            profile.setRegionCode(dto.regionCode());
        }
        userProfileRepository.save(profile);
        return ProfileVO.from(profile);
    }

    /**
     * 改密：校验旧密码 → 换哈希 → 吊销全部刷新令牌。
     *
     * <p>必须吊销：否则改密前泄漏的 refresh 还能继续换新令牌，
     * "改密码"就变成了心理安慰。</p>
     */
    @Transactional
    public void changePassword(ChangePasswordDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> BizException.of(ErrorCode.UNAUTHORIZED));

        if (!passwordEncoder.matches(dto.oldPassword(), account.getPasswordHash())) {
            throw BizException.of(ErrorCode.BAD_CREDENTIALS, "当前密码不正确");
        }
        if (dto.oldPassword().equals(dto.newPassword())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "新密码不能与当前密码相同");
        }

        account.setPasswordHash(passwordEncoder.encode(dto.newPassword()));
        int revoked = accountTokenService.revokeAll(accountId);
        log.info("账号修改密码 accountId={} 已吊销令牌数={}", accountId, revoked);
    }

    private Account createAccount(String username, String rawPassword, AccountRole role) {
        String normalized = username.trim();
        if (accountRepository.existsByUsername(normalized)) {
            throw BizException.of(ErrorCode.DUPLICATE_DATA, "用户名已被占用");
        }
        Account account = new Account();
        account.setUsername(normalized);
        account.setPasswordHash(passwordEncoder.encode(rawPassword));
        account.setRole(role);
        account.setStatus(AccountStatus.ENABLED);
        return accountRepository.save(account);
    }

    private void replaceFields(Long inheritorId, List<String> fieldCodes) {
        if (fieldCodes == null) {
            return;
        }
        inheritorFieldRepository.deleteByInheritorId(inheritorId);
        List<InheritorField> newFields = fieldCodes.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(String::trim)
                .distinct()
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
