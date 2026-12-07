package com.example.heritage.content.service;

import com.example.heritage.account.entity.Account;
import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.entity.UserProfile;
import com.example.heritage.account.repository.AccountRepository;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.account.repository.UserProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.content.dto.SignupDTO;
import com.example.heritage.content.entity.Activity;
import com.example.heritage.content.entity.ActivitySignup;
import com.example.heritage.content.enums.SignupStatus;
import com.example.heritage.content.repository.ActivityRepository;
import com.example.heritage.content.repository.ActivitySignupRepository;
import com.example.heritage.content.vo.SignupVO;
import com.example.heritage.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 活动报名与签到。
 *
 * <p>三件事都绕不开"名额"这一个共享资源，因此全部在这里处理，不让 ActivityService 插手：
 * 报名占用名额、取消释放名额、签到只改状态不动名额。</p>
 *
 * <p>名额的增减都走条件 UPDATE（见 {@code ActivityRepository.occupySeat}），
 * 不先查再改 —— 并发下两个请求可能同时通过"还剩 1 个"的检查。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SignupService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZONE);

    /** 签到窗口：活动开始前 60 分钟开放，结束后 24 小时内仍可补签 */
    private static final long CHECKIN_OPEN_MINUTES = 60;
    private static final long CHECKIN_CLOSE_HOURS = 24;

    private final ActivityRepository activityRepository;
    private final ActivitySignupRepository signupRepository;
    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final InheritorProfileRepository inheritorProfileRepository;

    // ---------------------------------------------------------------
    // 买家
    // ---------------------------------------------------------------

    /**
     * 报名。
     *
     * <p>重复报名的处理分两种，别看错：
     * 状态仍是"已报名/已签到"→ 40904 拒绝；
     * 状态是"已取消"→ 复用原记录重新占名额，不插新行（唯一键也不允许插）。</p>
     */
    @Transactional
    public SignupVO signup(Long activityId, SignupDTO dto) {
        Long accountId = SecurityUtils.currentAccountId();
        Activity activity = activityRepository.findById(activityId)
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "活动不存在或未通过审核"));

        Instant now = Instant.now();
        if (now.isBefore(activity.getSignupStart())) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "报名尚未开始");
        }
        if (now.isAfter(activity.getSignupEnd())) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "报名已截止");
        }
        if (now.isAfter(activity.getEndTime())) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "活动已结束，不能报名");
        }

        ActivitySignup existing = signupRepository.findByActivityIdAndAccountId(activityId, accountId)
                .orElse(null);
        if (existing != null && existing.getStatus() != SignupStatus.CANCELLED) {
            throw BizException.of(ErrorCode.DUPLICATE_SIGNUP, "你已报名该活动");
        }

        if (activityRepository.occupySeat(activityId) == 0) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "名额已满");
        }

        ActivitySignup signup = existing == null ? new ActivitySignup() : existing;
        if (existing == null) {
            signup.setActivityId(activityId);
            signup.setAccountId(accountId);
            signup.setSignupNo(nextSignupNo());
        }
        signup.setStatus(SignupStatus.SIGNED_UP);
        signup.setCheckedInAt(null);
        signup.setRemark(dto == null ? null : dto.remark());
        signupRepository.save(signup);

        log.info("活动 {} 报名成功 account={} signupNo={}", activityId, accountId, signup.getSignupNo());
        return SignupVO.of(signup, activity.getTitle(), activity.getStartTime(), null, null);
    }

    /**
     * 取消报名。
     *
     * <p>已签到不能取消：签到意味着人已到场，名额已经用掉了，
     * 允许取消会让"现场人数"与"报名人数"对不上。</p>
     */
    @Transactional
    public SignupVO cancel(Long signupId) {
        Long accountId = SecurityUtils.currentAccountId();
        ActivitySignup signup = requireSignup(signupId);
        if (!Objects.equals(signup.getAccountId(), accountId)) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能操作自己的报名");
        }
        if (signup.getStatus() == SignupStatus.CANCELLED) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "该报名已取消");
        }
        if (signup.getStatus() == SignupStatus.CHECKED_IN) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "已签到的报名不能取消");
        }

        signup.setStatus(SignupStatus.CANCELLED);
        activityRepository.releaseSeat(signup.getActivityId());

        Activity activity = activityRepository.findById(signup.getActivityId()).orElse(null);
        log.info("取消报名 signup={} activity={}", signupId, signup.getActivityId());
        return SignupVO.of(signup, activity == null ? null : activity.getTitle(),
                activity == null ? null : activity.getStartTime(), null, null);
    }

    @Transactional(readOnly = true)
    public PageResult<SignupVO> myPage(SignupStatus status, int page, int size) {
        Long accountId = SecurityUtils.currentAccountId();
        Page<ActivitySignup> result = status == null
                ? signupRepository.findByAccountIdOrderByIdDesc(accountId, PageRequests.of(page, size))
                : signupRepository.findByAccountIdAndStatusOrderByIdDesc(accountId, status,
                PageRequests.of(page, size));

        Map<Long, Activity> activities = activitiesOf(result.getContent());
        List<SignupVO> records = result.getContent().stream()
                .map(signup -> {
                    Activity activity = activities.get(signup.getActivityId());
                    return SignupVO.of(signup,
                            activity == null ? null : activity.getTitle(),
                            activity == null ? null : activity.getStartTime(), null, null);
                })
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    // ---------------------------------------------------------------
    // 卖家（传承人）
    // ---------------------------------------------------------------

    /**
     * 报名名单。
     *
     * <p>默认不含"已取消"：卖家要的是能到场的人。要查历史时显式传 {@code status=CANCELLED}。</p>
     */
    @Transactional(readOnly = true)
    public PageResult<SignupVO> activitySignups(Long activityId, SignupStatus status, int page, int size) {
        requireOwnActivity(activityId);
        Page<ActivitySignup> result = status == null
                ? signupRepository.findByActivityIdOrderByIdAsc(activityId, PageRequests.of(page, size))
                : signupRepository.findByActivityIdAndStatusOrderByIdAsc(activityId, status,
                PageRequests.of(page, size));

        Activity activity = activityRepository.findById(activityId).orElse(null);
        Map<Long, Account> accounts = accountsOf(result.getContent());
        Map<Long, UserProfile> profiles = profilesOf(result.getContent());

        List<SignupVO> records = result.getContent().stream()
                .map(signup -> {
                    Account account = accounts.get(signup.getAccountId());
                    UserProfile profile = profiles.get(signup.getAccountId());
                    String name = displayName(profile, account);
                    String phone = profile == null ? null : profile.getPhone();
                    return SignupVO.of(signup,
                            activity == null ? null : activity.getTitle(),
                            activity == null ? null : activity.getStartTime(),
                            name, phone);
                })
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    /**
     * 现场签到。
     *
     * <p>时间窗放宽到"开始前 60 分钟 ~ 结束后 24 小时"：提前到场的人要被认，
     * 结束后补签（工作人员忘了点）也要能补。</p>
     */
    @Transactional
    public SignupVO checkIn(Long signupId) {
        ActivitySignup signup = requireSignup(signupId);
        Activity activity = requireOwnActivity(signup.getActivityId());

        if (signup.getStatus() == SignupStatus.CANCELLED) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "该报名已取消，不能签到");
        }
        if (signup.getStatus() == SignupStatus.CHECKED_IN) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "该报名已签到");
        }

        Instant now = Instant.now();
        Instant openAt = activity.getStartTime().minusSeconds(CHECKIN_OPEN_MINUTES * 60);
        Instant closeAt = activity.getEndTime().plusSeconds(CHECKIN_CLOSE_HOURS * 3600);
        if (now.isBefore(openAt)) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "签到尚未开始，活动开始前 60 分钟开放签到");
        }
        if (now.isAfter(closeAt)) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "签到已结束，请在活动结束后 24 小时内补签");
        }

        signup.setStatus(SignupStatus.CHECKED_IN);
        signup.setCheckedInAt(now);
        log.info("签到成功 signup={} activity={} signupNo={}",
                signupId, activity.getId(), signup.getSignupNo());

        Account account = accountRepository.findById(signup.getAccountId()).orElse(null);
        UserProfile profile = userProfileRepository.findByAccountId(signup.getAccountId()).orElse(null);
        return SignupVO.of(signup, activity.getTitle(), activity.getStartTime(),
                displayName(profile, account), profile == null ? null : profile.getPhone());
    }

    // ---------------------------------------------------------------

    /**
     * 报名号：日期 + 6 位随机数。
     *
     * <p>不用自增 ID 拼：报名号会印在纸质凭证上，连号会暴露"今天只有几个人报名"。
     * 碰撞概率足够低，仍查一次库兜底。</p>
     */
    private String nextSignupNo() {
        for (int i = 0; i < 10; i++) {
            String candidate = "SU" + NO_DATE.format(Instant.now())
                    + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
            if (!signupRepository.existsBySignupNo(candidate)) {
                return candidate;
            }
        }
        throw BizException.of(ErrorCode.INTERNAL_ERROR, "报名号生成失败，请重试");
    }

    private ActivitySignup requireSignup(Long id) {
        return signupRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "报名记录不存在"));
    }

    private Activity requireOwnActivity(Long activityId) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "活动不存在"));
        InheritorProfile profile = inheritorProfileRepository.findByAccountId(SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "尚未提交传承人入驻申请"));
        if (!Objects.equals(activity.getInheritorId(), profile.getId())) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能查看自己活动的报名");
        }
        return activity;
    }

    private Map<Long, Activity> activitiesOf(List<ActivitySignup> signups) {
        List<Long> ids = signups.stream().map(ActivitySignup::getActivityId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return activityRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Activity::getId, Function.identity()));
    }

    private Map<Long, Account> accountsOf(List<ActivitySignup> signups) {
        List<Long> ids = signups.stream().map(ActivitySignup::getAccountId).distinct().toList();
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return accountRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));
    }

    private Map<Long, UserProfile> profilesOf(List<ActivitySignup> signups) {
        List<Long> ids = signups.stream().map(ActivitySignup::getAccountId).distinct().toList();
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return userProfileRepository.findByAccountIdIn(ids).stream()
                .collect(Collectors.toMap(UserProfile::getAccountId, Function.identity()));
    }

    private String displayName(UserProfile profile, Account account) {
        if (profile != null && StringUtils.hasText(profile.getNickname())) {
            return profile.getNickname();
        }
        return account == null ? null : account.getUsername();
    }
}
