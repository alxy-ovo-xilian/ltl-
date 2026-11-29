package com.ltl.runclub.module.activity.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.module.activity.entity.Activity;
import com.ltl.runclub.module.activity.entity.ActivityGroup;
import com.ltl.runclub.module.activity.mapper.ActivityGroupMapper;
import com.ltl.runclub.module.activity.mapper.ActivityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 活动服务：CRUD + 状态机 + 审核
 * 状态机：草稿(0)→待审核(1)→报名中(2)→报名截止(3)→进行中(4)→已结束(5)；
 *         待审核→审核驳回(7)；报名中/报名截止→已取消(6)
 */
@Service
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityMapper activityMapper;
    private final ActivityGroupMapper activityGroupMapper;

    /** 创建活动（草稿），可按组设名额 */
    @Transactional
    public Long create(Activity activity, List<ActivityGroup> groupQuotas, Long createBy) {
        validateDeadline(activity);
        activity.setStatus(0);
        activity.setEnrolledCount(0);
        activity.setCreateBy(createBy);
        if (activity.getSignWindowBefore() == null) activity.setSignWindowBefore(30);
        if (activity.getSignWindowAfter() == null) activity.setSignWindowAfter(30);
        activityMapper.insert(activity);
        if (groupQuotas != null) {
            for (ActivityGroup g : groupQuotas) {
                g.setActivityId(activity.getId());
                g.setEnrolledCount(0);
                activityGroupMapper.insert(g);
            }
        }
        return activity.getId();
    }

    public void update(Long id, Activity activity, List<ActivityGroup> groupQuotas) {
        Activity exist = getOrThrow(id);
        // 仅草稿/驳回可编辑
        if (exist.getStatus() != 0 && exist.getStatus() != 7) {
            throw new BusinessException(ErrorCode.ACTIVITY_STATUS_INVALID, "仅草稿或驳回状态可编辑");
        }
        validateDeadline(activity);
        activity.setId(id);
        activity.setStatus(exist.getStatus());
        activity.setEnrolledCount(exist.getEnrolledCount());
        activity.setCreateBy(exist.getCreateBy());
        activity.setVersion(exist.getVersion());
        activityMapper.updateById(activity);
        if (groupQuotas != null) {
            activityGroupMapper.delete(Wrappers.<ActivityGroup>lambdaQuery().eq(ActivityGroup::getActivityId, id));
            for (ActivityGroup g : groupQuotas) {
                g.setActivityId(id);
                g.setEnrolledCount(0);
                activityGroupMapper.insert(g);
            }
        }
    }

    /** 提交审核：草稿/驳回 → 待审核 */
    public void submit(Long id) {
        Activity a = getOrThrow(id);
        if (a.getStatus() != 0 && a.getStatus() != 7) {
            throw new BusinessException(ErrorCode.ACTIVITY_STATUS_INVALID, "仅草稿或驳回可提交审核");
        }
        a.setStatus(1);
        activityMapper.updateById(a);
    }

    /** 审核：待审核 → 报名中(通过) / 审核驳回 */
    public void audit(Long id, boolean pass, String remark) {
        Activity a = getOrThrow(id);
        if (a.getStatus() != 1) {
            throw new BusinessException(ErrorCode.ACTIVITY_STATUS_INVALID, "仅待审核活动可审核");
        }
        a.setStatus(pass ? 2 : 7);
        a.setAuditRemark(remark);
        activityMapper.updateById(a);
    }

    /** 取消活动：报名中/报名截止 → 已取消 */
    @Transactional
    public void cancel(Long id) {
        Activity a = getOrThrow(id);
        if (a.getStatus() != 2 && a.getStatus() != 3) {
            throw new BusinessException(ErrorCode.ACTIVITY_STATUS_INVALID, "仅报名中或报名截止可取消");
        }
        a.setStatus(6);
        activityMapper.updateById(a);
        // 联动：报名全部置为"活动取消"(4) —— 由 SignupService 处理，这里仅改活动
    }

    public PageResult<Activity> page(long pageNum, long pageSize, Long clubId, Integer status, String keyword) {
        Page<Activity> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<Activity>lambdaQuery().orderByDesc(Activity::getId);
        if (clubId != null) w.eq(Activity::getClubId, clubId);
        if (status != null) w.eq(Activity::getStatus, status);
        if (keyword != null && !keyword.isBlank()) w.like(Activity::getTitle, keyword);
        // 列表不返回大字段
        w.select(Activity.class, f -> !"description".equals(f.getProperty()) && !"notice".equals(f.getProperty()));
        Page<Activity> r = activityMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    public Activity detail(Long id) {
        return getOrThrow(id);
    }

    public List<ActivityGroup> listGroups(Long activityId) {
        return activityGroupMapper.selectList(Wrappers.<ActivityGroup>lambdaQuery()
                .eq(ActivityGroup::getActivityId, activityId));
    }

    public Activity getOrThrow(Long id) {
        Activity a = activityMapper.selectById(id);
        if (a == null) throw new BusinessException(ErrorCode.ACTIVITY_NOT_FOUND);
        return a;
    }

    private void validateDeadline(Activity a) {
        if (a.getSignDeadline() != null && a.getStartTime() != null
                && a.getSignDeadline().isAfter(a.getStartTime())) {
            throw new BusinessException(ErrorCode.DEADLINE_INVALID);
        }
    }
}
