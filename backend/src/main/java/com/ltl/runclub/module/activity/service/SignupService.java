package com.ltl.runclub.module.activity.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.module.activity.entity.Activity;
import com.ltl.runclub.module.activity.entity.ActivityGroup;
import com.ltl.runclub.module.activity.entity.ActivitySignup;
import com.ltl.runclub.module.activity.entity.ActivityWaitlist;
import com.ltl.runclub.module.activity.mapper.ActivityGroupMapper;
import com.ltl.runclub.module.activity.mapper.ActivityMapper;
import com.ltl.runclub.module.activity.mapper.ActivitySignupMapper;
import com.ltl.runclub.module.activity.mapper.ActivityWaitlistMapper;
import com.ltl.runclub.module.club.entity.ClubMember;
import com.ltl.runclub.module.club.mapper.ClubMemberMapper;
import com.ltl.runclub.module.point.service.PointService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 报名服务：报名（防超卖）/ 取消 / 候补递补
 * 防超卖：条件更新 tryOccupySeat（enrolled_count<quota 才+1）+ 唯一索引 uk_activity_user 双保险，同事务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SignupService {

    private final ActivityMapper activityMapper;
    private final ActivityGroupMapper groupMapper;
    private final ActivitySignupMapper signupMapper;
    private final ActivityWaitlistMapper waitlistMapper;
    private final ActivityService activityService;
    private final ClubMemberMapper clubMemberMapper;
    private final PointService pointService;

    /**
     * 报名：返回 signupId；名额满则抛 QUOTA_FULL 并自动加入候补
     */
    @Transactional
    public Long signup(Long activityId, Long userId, Long groupId,
                       String emergencyName, String emergencyPhone, Integer source) {
        Activity activity = activityService.getOrThrow(activityId);

        // 报名资格校验：必须是本跑团有效成员
        Long memberCount = clubMemberMapper.selectCount(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, activity.getClubId())
                .eq(ClubMember::getUserId, userId)
                .eq(ClubMember::getStatus, 1));
        if (memberCount == 0) {
            throw new BusinessException(ErrorCode.NOT_CLUB_MEMBER, "仅本跑团成员可报名");
        }

        // 活动状态校验：仅报名中可报名
        if (activity.getStatus() != 2) {
            throw new BusinessException(ErrorCode.ACTIVITY_STATUS_INVALID, "活动当前不在报名中");
        }
        // 截止校验
        if (activity.getSignDeadline() != null && LocalDateTime.now().isAfter(activity.getSignDeadline())) {
            throw new BusinessException(ErrorCode.SIGNUP_CLOSED);
        }
        // 重复报名校验（预判，最终靠唯一索引）
        Long exists = signupMapper.selectCount(Wrappers.<ActivitySignup>lambdaQuery()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq(ActivitySignup::getUserId, userId)
                .ne(ActivitySignup::getStatus, 0)); // 非已取消
        if (exists > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_SIGNUP);
        }

        // 分组名称快照 + 分组名额占位
        String groupName = null;
        Long activityGroupId = null;
        if (groupId != null) {
            ActivityGroup ag = groupMapper.selectOne(Wrappers.<ActivityGroup>lambdaQuery()
                    .eq(ActivityGroup::getActivityId, activityId)
                    .eq(ActivityGroup::getGroupId, groupId));
            if (ag != null) {
                activityGroupId = ag.getId();
                groupName = ag.getGroupName();
                int g = groupMapper.tryOccupySeat(ag.getId());
                if (g == 0) {
                    throw new BusinessException(ErrorCode.QUOTA_FULL, "该配速组名额已满");
                }
            }
        }

        // 原子占活动名额（防超卖核心）
        int rows = activityMapper.tryOccupySeat(activityId);
        if (rows == 0) {
            // 名额已满 → 回滚分组占位，加入候补（新事务? 这里同事务内回滚会丢候补，改为抛异常由上层处理）
            if (activityGroupId != null) groupMapper.releaseSeat(activityGroupId);
            throw new BusinessException(ErrorCode.QUOTA_FULL);
        }

        // 写报名记录
        ActivitySignup signup = new ActivitySignup();
        signup.setActivityId(activityId);
        signup.setClubId(activity.getClubId());
        signup.setUserId(userId);
        signup.setGroupId(groupId);
        signup.setGroupName(groupName);
        signup.setEmergencyName(emergencyName);
        signup.setEmergencyPhone(emergencyPhone);
        signup.setHealthPromise(1);
        signup.setFeeAmount(activity.getFeeAmount() == null ? BigDecimal.ZERO : activity.getFeeAmount());
        signup.setPointRuleVer(activity.getPointRuleVer());
        signup.setStatus(1);
        signup.setSource(source == null ? 1 : source);
        try {
            signupMapper.insert(signup);
        } catch (DuplicateKeyException e) {
            // 唯一索引拦截重复（并发下同一用户重复提交）
            throw new BusinessException(ErrorCode.DUPLICATE_SIGNUP);
        }
        // 报名成功发积分（弱一致：失败不阻塞、不回滚报名主流程）
        try {
            pointService.award(activity.getClubId(), userId, "SIGNUP", signup.getId(), 2);
        } catch (Exception e) {
            log.warn("报名成功发积分失败(不影响报名): activity={}, user={}", activityId, userId, e);
        }
        return signup.getId();
    }

    /** 加入候补 */
    @Transactional
    public void joinWaitlist(Long activityId, Long userId, Long groupId) {
        Long cnt = waitlistMapper.selectCount(Wrappers.<ActivityWaitlist>lambdaQuery()
                .eq(ActivityWaitlist::getActivityId, activityId)
                .eq(ActivityWaitlist::getUserId, userId));
        if (cnt > 0) return;
        Long maxSeq = waitlistMapper.selectCount(Wrappers.<ActivityWaitlist>lambdaQuery()
                .eq(ActivityWaitlist::getActivityId, activityId)
                .eq(ActivityWaitlist::getStatus, 0));
        ActivityWaitlist w = new ActivityWaitlist();
        w.setActivityId(activityId);
        w.setUserId(userId);
        w.setGroupId(groupId);
        w.setSeq(maxSeq.intValue() + 1);
        w.setStatus(0);
        waitlistMapper.insert(w);
    }

    /**
     * 取消报名：释放名额 + 自动递补第一个候补（事务内完成）
     */
    @Transactional
    public void cancel(Long activityId, Long userId, boolean byCaptain) {
        Activity activity = activityService.getOrThrow(activityId);
        ActivitySignup signup = signupMapper.selectOne(Wrappers.<ActivitySignup>lambdaQuery()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq(ActivitySignup::getUserId, userId)
                .eq(ActivitySignup::getStatus, 1));
        if (signup == null) {
            throw new BusinessException(ErrorCode.DUPLICATE_SIGNUP, "无有效报名记录");
        }
        // 截止后/开始后：跑友不能自助取消，只能团长移除
        if (!byCaptain) {
            if (activity.getStatus() != 2) {
                throw new BusinessException(ErrorCode.ACTIVITY_STATUS_INVALID, "非报名中不可自助取消");
            }
            if (activity.getSignDeadline() != null && LocalDateTime.now().isAfter(activity.getSignDeadline())) {
                throw new BusinessException(ErrorCode.SIGNUP_CLOSED, "报名已截止，仅团长可移除");
            }
        }
        // 释放名额
        signup.setStatus(0); // 已取消
        signupMapper.updateById(signup);
        activityMapper.releaseSeat(activityId);
        if (signup.getGroupId() != null) {
            ActivityGroup ag = groupMapper.selectOne(Wrappers.<ActivityGroup>lambdaQuery()
                    .eq(ActivityGroup::getActivityId, activityId)
                    .eq(ActivityGroup::getGroupId, signup.getGroupId()));
            if (ag != null) groupMapper.releaseSeat(ag.getId());
        }
        // 候补递补（幂等：同一候补只递补一次）
        promoteFirstWaitlist(activityId);
    }

    /** 递补第一个候补到报名 */
    private void promoteFirstWaitlist(Long activityId) {
        ActivityWaitlist first = waitlistMapper.selectOne(Wrappers.<ActivityWaitlist>lambdaQuery()
                .eq(ActivityWaitlist::getActivityId, activityId)
                .eq(ActivityWaitlist::getStatus, 0)
                .orderByAsc(ActivityWaitlist::getSeq)
                .last("LIMIT 1"));
        if (first == null) return;
        // 占名额
        int rows = activityMapper.tryOccupySeat(activityId);
        if (rows == 0) return; // 仍满（并发情况下可能已被占）
        Activity activity = activityService.getOrThrow(activityId);
        // 建报名
        ActivitySignup signup = new ActivitySignup();
        signup.setActivityId(activityId);
        signup.setClubId(activity.getClubId());
        signup.setUserId(first.getUserId());
        signup.setGroupId(first.getGroupId());
        signup.setHealthPromise(1);
        signup.setFeeAmount(activity.getFeeAmount() == null ? BigDecimal.ZERO : activity.getFeeAmount());
        signup.setStatus(1);
        signup.setSource(1);
        signupMapper.insert(signup);
        // 更新候补为已递补
        first.setStatus(1);
        waitlistMapper.updateById(first);
    }

    /** 我的报名 */
    public PageResult<ActivitySignup> mySignups(Long userId, long pageNum, long pageSize) {
        Page<ActivitySignup> page = new Page<>(pageNum, pageSize);
        Page<ActivitySignup> r = signupMapper.selectPage(page,
                Wrappers.<ActivitySignup>lambdaQuery()
                        .eq(ActivitySignup::getUserId, userId)
                        .orderByDesc(ActivitySignup::getId));
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    /** 报名名单（团长） */
    public PageResult<ActivitySignup> pageSignups(Long activityId, long pageNum, long pageSize,
                                                  Integer status, Long groupId) {
        Page<ActivitySignup> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<ActivitySignup>lambdaQuery()
                .eq(ActivitySignup::getActivityId, activityId)
                .orderByAsc(ActivitySignup::getId);
        if (status != null) w.eq(ActivitySignup::getStatus, status);
        if (groupId != null) w.eq(ActivitySignup::getGroupId, groupId);
        Page<ActivitySignup> r = signupMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    /** 取消活动时批量置报名为"活动取消" */
    @Transactional
    public void cancelByActivity(Long activityId) {
        signupMapper.update(null, Wrappers.<ActivitySignup>lambdaUpdate()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq(ActivitySignup::getStatus, 1)
                .set(ActivitySignup::getStatus, 4));
    }
}
