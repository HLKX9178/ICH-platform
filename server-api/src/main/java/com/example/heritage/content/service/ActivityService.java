package com.example.heritage.content.service;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.content.dto.ActivityAuditDTO;
import com.example.heritage.content.dto.ActivitySaveDTO;
import com.example.heritage.content.entity.Activity;
import com.example.heritage.content.entity.ActivitySignup;
import com.example.heritage.content.enums.ActivityState;
import com.example.heritage.content.repository.ActivityRepository;
import com.example.heritage.content.repository.ActivitySignupRepository;
import com.example.heritage.content.vo.ActivityDetailVO;
import com.example.heritage.content.vo.ActivityListVO;
import com.example.heritage.content.vo.SignupVO;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 活动：前台浏览、传承人维护、后台审核。
 *
 * <p>报名与签到放在 {@link SignupService}：二者要动名额与报名记录，
 * 混进来会让这个类既管内容又管交易，出问题时不好定位。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final ActivitySignupRepository signupRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final HeritageProjectRepository projectRepository;

    // ---------------------------------------------------------------
    // 前台
    // ---------------------------------------------------------------

    /**
     * 前台活动分页。
     *
     * <p>默认只返回"尚未结束"的活动：列表按开始时间升序，把历史场次混进来会让
     * 第一页全是过期活动。要看历史，显式传 {@code state=ENDED}。</p>
     */
    @Transactional(readOnly = true)
    public PageResult<ActivityListVO> publicPage(String keyword, Long projectId, Long inheritorId,
                                                 ActivityState state, int page, int size) {
        Instant now = Instant.now();
        Specification<Activity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("auditStatus"), AuditStatus.PASSED));
            if (projectId != null) {
                predicates.add(cb.equal(root.get("projectId"), projectId));
            }
            if (inheritorId != null) {
                predicates.add(cb.equal(root.get("inheritorId"), inheritorId));
            }
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("summary")), like)));
            }
            if (state == ActivityState.UPCOMING) {
                predicates.add(cb.greaterThan(root.get("startTime"), now));
            } else if (state == ActivityState.ONGOING) {
                predicates.add(cb.and(cb.lessThanOrEqualTo(root.get("startTime"), now),
                        cb.greaterThanOrEqualTo(root.get("endTime"), now)));
            } else if (state == ActivityState.ENDED) {
                predicates.add(cb.lessThan(root.get("endTime"), now));
            } else {
                // 不传 state 时默认排除已结束：列表按开始时间升序，
                // 若把历史活动也带进来，最前面全是点不进去的过期场次
                predicates.add(cb.greaterThanOrEqualTo(root.get("endTime"), now));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        // 按开始时间升序：访客关心"最近能参加哪一场"，而不是"最新发布的哪一场"
        return pageOf(spec, page, size, Sort.by(Sort.Order.asc("startTime"), Sort.Order.asc("id")), now);
    }

    /**
     * 前台活动详情。
     *
     * <p>登录者额外带上自己的报名记录（{@code mySignup}），前端据此决定按钮是
     * "立即报名 / 已报名 / 已签到 / 已取消可重新报名"。未登录就全为 null。</p>
     */
    @Transactional(readOnly = true)
    public ActivityDetailVO publicDetail(Long id) {
        Activity activity = activityRepository.findById(id)
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "活动不存在或未通过审核"));

        Instant now = Instant.now();
        ActivitySignup mine = SecurityUtils.currentOrEmpty()
                .flatMap(account -> signupRepository.findByActivityIdAndAccountId(id, account.accountId()))
                .orElse(null);
        SignupVO mySignup = mine == null ? null
                : SignupVO.of(mine, activity.getTitle(), activity.getStartTime(), null, null);

        return ActivityDetailVO.of(activity, projectNameOf(activity.getProjectId()),
                inheritorNameOf(activity.getInheritorId()), now,
                signupOpen(activity, now), mySignup);
    }

    // ---------------------------------------------------------------
    // 传承人工作台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ActivityListVO> myPage(AuditStatus auditStatus, int page, int size) {
        InheritorProfile profile = myProfile();
        Instant now = Instant.now();
        Specification<Activity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("inheritorId"), profile.getId()));
            if (auditStatus != null) {
                predicates.add(cb.equal(root.get("auditStatus"), auditStatus));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size, Sort.by(Sort.Direction.DESC, "id"), now);
    }

    @Transactional(readOnly = true)
    public ActivityDetailVO myDetail(Long id) {
        Activity activity = requireOwnActivity(id);
        return ActivityDetailVO.of(activity, projectNameOf(activity.getProjectId()),
                inheritorNameOf(activity.getInheritorId()), Instant.now(), false, null);
    }

    @Transactional
    public ActivityDetailVO create(ActivitySaveDTO dto) {
        InheritorProfile profile = myProfile();
        if (profile.getAuditStatus() != AuditStatus.PASSED) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "档案通过审核后才能发布活动");
        }
        requireProjectExists(dto.projectId());
        validateWindow(dto, 0);

        Activity activity = new Activity();
        activity.setInheritorId(profile.getId());
        apply(activity, dto);
        activity.setSignupCount(0);
        activity.setAuditStatus(AuditStatus.PENDING);
        activityRepository.save(activity);

        log.info("新增活动 id={} title={} 主办={}", activity.getId(), activity.getTitle(), profile.getId());
        return ActivityDetailVO.of(activity, projectNameOf(activity.getProjectId()),
                profile.getRealName(), Instant.now(), false, null);
    }

    @Transactional
    public ActivityDetailVO update(Long id, ActivitySaveDTO dto) {
        Activity activity = requireOwnActivity(id);
        requireProjectExists(dto.projectId());
        // 名额不能改到比已报名人数还少：否则这些人的报名记录会指向一场"不存在的位置"
        validateWindow(dto, activity.getSignupCount());

        apply(activity, dto);
        // 已通过的活动改了关键内容要重新审核，与作品/商品的规则一致
        if (activity.getAuditStatus() == AuditStatus.PASSED) {
            activity.setAuditStatus(AuditStatus.PENDING);
            activity.setReviewerId(null);
            activity.setReviewedAt(null);
            activity.setReviewComment(null);
            log.info("活动 {} 内容变更，已退回待审核", id);
        }
        return ActivityDetailVO.of(activity, projectNameOf(activity.getProjectId()),
                inheritorNameOf(activity.getInheritorId()), Instant.now(), false, null);
    }

    @Transactional
    public void delete(Long id) {
        Activity activity = requireOwnActivity(id);
        if (activity.getSignupCount() > 0) {
            throw BizException.of(ErrorCode.STATE_CONFLICT, "已有人报名，不能删除，请改为下架或取消活动");
        }
        activityRepository.delete(activity);
        log.info("删除活动 id={} title={}", id, activity.getTitle());
    }

    // ---------------------------------------------------------------
    // 后台
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResult<ActivityListVO> adminPage(AuditStatus auditStatus, String keyword, int page, int size) {
        Instant now = Instant.now();
        Specification<Activity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (auditStatus != null) {
                predicates.add(cb.equal(root.get("auditStatus"), auditStatus));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return pageOf(spec, page, size, Sort.by(Sort.Direction.DESC, "id"), now);
    }

    @Transactional(readOnly = true)
    public ActivityDetailVO adminDetail(Long id) {
        Activity activity = requireActivity(id);
        return ActivityDetailVO.of(activity, projectNameOf(activity.getProjectId()),
                inheritorNameOf(activity.getInheritorId()), Instant.now(), false, null);
    }

    @Transactional
    public ActivityDetailVO audit(Long id, ActivityAuditDTO dto) {
        Activity activity = requireActivity(id);
        if (dto.auditStatus() != AuditStatus.PASSED && dto.auditStatus() != AuditStatus.REJECTED) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "审核结论只能是通过或驳回");
        }
        if (dto.auditStatus() == AuditStatus.REJECTED && !StringUtils.hasText(dto.reviewComment())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "驳回时必须填写审核意见");
        }
        activity.setAuditStatus(dto.auditStatus());
        activity.setReviewerId(SecurityUtils.currentAccountId());
        activity.setReviewedAt(Instant.now());
        activity.setReviewComment(dto.reviewComment());
        log.info("活动 {} 审核结论 {} 审核人 {}", id, dto.auditStatus(), activity.getReviewerId());
        return ActivityDetailVO.of(activity, projectNameOf(activity.getProjectId()),
                inheritorNameOf(activity.getInheritorId()), Instant.now(), false, null);
    }

    // ---------------------------------------------------------------

    /**
     * 当前是否可报名。四个条件缺一不可，前端拿这个字段直接控制按钮。
     */
    public static boolean signupOpen(Activity activity, Instant now) {
        if (activity.getAuditStatus() != AuditStatus.PASSED) {
            return false;
        }
        if (now.isBefore(activity.getSignupStart()) || now.isAfter(activity.getSignupEnd())) {
            return false;
        }
        // 活动已结束就不能报名，哪怕报名窗口还没关（运营把截止时间填晚了也要挡住）
        if (now.isAfter(activity.getEndTime())) {
            return false;
        }
        return activity.getSignupCount() < activity.getCapacity();
    }

    /**
     * 校验三个时间窗与名额。
     *
     * <p>库里有 check 约束兜底，这里再校验一次是为了给出"报名截止不能晚于活动结束"
     * 这样的中文提示，而不是让用户看到一句"违反约束 ck_activity_signup_before_end"。</p>
     */
    private void validateWindow(ActivitySaveDTO dto, int currentSignups) {
        if (!dto.endTime().isAfter(dto.startTime())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "活动结束时间必须晚于开始时间");
        }
        if (!dto.signupEnd().isAfter(dto.signupStart())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "报名截止时间必须晚于报名开始时间");
        }
        if (dto.signupEnd().isAfter(dto.endTime())) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "报名截止时间不能晚于活动结束时间");
        }
        if (currentSignups > 0 && dto.capacity() < currentSignups) {
            throw BizException.of(ErrorCode.STATE_CONFLICT,
                    "名额不能小于已报名人数（当前 " + currentSignups + " 人）");
        }
    }

    private void apply(Activity activity, ActivitySaveDTO dto) {
        activity.setTitle(dto.title().trim());
        activity.setProjectId(dto.projectId());
        activity.setCover(dto.cover());
        activity.setSummary(dto.summary());
        activity.setContent(dto.content());
        activity.setLocationName(dto.locationName());
        activity.setAddress(dto.address());
        activity.setLng(dto.lng());
        activity.setLat(dto.lat());
        activity.setStartTime(dto.startTime());
        activity.setEndTime(dto.endTime());
        activity.setSignupStart(dto.signupStart());
        activity.setSignupEnd(dto.signupEnd());
        activity.setCapacity(dto.capacity());
        // 统一两位小数：前端展示统一 toFixed(2)，但接口自身也该稳定输出 0.00 而不是 0
        activity.setFee(dto.fee() == null ? BigDecimal.ZERO.setScale(2) : dto.fee().setScale(2));
        activity.setContact(dto.contact());
    }

    private Activity requireActivity(Long id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "活动不存在"));
    }

    private Activity requireOwnActivity(Long id) {
        Activity activity = requireActivity(id);
        InheritorProfile profile = myProfile();
        if (!Objects.equals(activity.getInheritorId(), profile.getId())) {
            throw BizException.of(ErrorCode.NOT_OWNER, "只能操作自己发布的活动");
        }
        return activity;
    }

    private InheritorProfile myProfile() {
        return inheritorProfileRepository.findByAccountId(SecurityUtils.currentAccountId())
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "尚未提交传承人入驻申请"));
    }

    private void requireProjectExists(Long projectId) {
        if (projectId != null && !projectRepository.existsById(projectId)) {
            throw BizException.of(ErrorCode.NOT_FOUND, "关联项目不存在");
        }
    }

    private PageResult<ActivityListVO> pageOf(Specification<Activity> spec, int page, int size,
                                              Sort sort, Instant now) {
        Page<Activity> result = activityRepository.findAll(spec, PageRequests.of(page, size, sort));
        List<Activity> activities = result.getContent();

        Map<Long, String> projectNames = new HashMap<>();
        List<Long> projectIds = activities.stream()
                .map(Activity::getProjectId).filter(Objects::nonNull).distinct().toList();
        if (!projectIds.isEmpty()) {
            for (HeritageProject project : projectRepository.findAllById(projectIds)) {
                projectNames.put(project.getId(), project.getName());
            }
        }

        Map<Long, String> inheritorNames = new HashMap<>();
        List<Long> inheritorIds = activities.stream()
                .map(Activity::getInheritorId).distinct().toList();
        if (!inheritorIds.isEmpty()) {
            for (InheritorProfile profile : inheritorProfileRepository.findAllById(inheritorIds)) {
                inheritorNames.put(profile.getId(), profile.getRealName());
            }
        }

        List<ActivityListVO> records = activities.stream()
                .map(activity -> ActivityListVO.of(activity,
                        activity.getProjectId() == null ? null : projectNames.get(activity.getProjectId()),
                        inheritorNames.get(activity.getInheritorId()),
                        now, signupOpen(activity, now)))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    private String projectNameOf(Long projectId) {
        if (projectId == null) {
            return null;
        }
        return projectRepository.findById(projectId).map(HeritageProject::getName).orElse(null);
    }

    private String inheritorNameOf(Long inheritorId) {
        return inheritorProfileRepository.findById(inheritorId)
                .map(InheritorProfile::getRealName).orElse(null);
    }

    /** 供 SignupService 复用：活动必须存在且通过审核才允许报名 */
    Activity requirePassedActivity(Long id) {
        return activityRepository.findById(id)
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "活动不存在或未通过审核"));
    }
}
