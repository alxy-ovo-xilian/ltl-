package com.ltl.runclub.module.club.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.module.club.entity.Club;
import com.ltl.runclub.module.club.entity.ClubGroup;
import com.ltl.runclub.module.club.entity.ClubJoinApply;
import com.ltl.runclub.module.club.entity.ClubMember;
import com.ltl.runclub.module.club.mapper.ClubGroupMapper;
import com.ltl.runclub.module.club.mapper.ClubJoinApplyMapper;
import com.ltl.runclub.module.club.mapper.ClubMapper;
import com.ltl.runclub.module.club.mapper.ClubMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 成员服务：入团申请/审核、成员列表/移除/设管理员/转让团长、配速分组
 */
@Service
@RequiredArgsConstructor
public class MemberService {

    private final ClubJoinApplyMapper applyMapper;
    private final ClubMemberMapper memberMapper;
    private final ClubGroupMapper groupMapper;
    private final ClubMapper clubMapper;

    /** 提交入团申请（或邀请码直接入团），加入方式与邀请码以数据库为准 */
    @Transactional
    public void apply(Long clubId, Long userId, String remark, String inviteCode) {
        Club club = clubMapper.selectById(clubId);
        if (club == null) throw new BusinessException(ErrorCode.CLUB_NOT_FOUND);
        if (club.getAuditStatus() != null && club.getAuditStatus() != 1) {
            throw new BusinessException(ErrorCode.CLUB_NOT_FOUND, "跑团尚未通过入驻审核");
        }
        // 已是成员
        ClubMember exist = memberMapper.selectOne(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId).eq(ClubMember::getUserId, userId));
        if (exist != null && exist.getStatus() != null && exist.getStatus() == 1) {
            throw new BusinessException(ErrorCode.ALREADY_IN_CLUB);
        }
        // 邀请码入团：校验通过直接成为成员
        if (club.getJoinType() != null && club.getJoinType() == 2
                && inviteCode != null && inviteCode.equals(club.getInviteCode())) {
            joinDirect(clubId, userId);
            return;
        }
        // 无需审核：直接加入
        if (club.getJoinAudit() != null && club.getJoinAudit() == 0) {
            joinDirect(clubId, userId);
            return;
        }
        // 普通申请：创建待审核申请（避免重复待审）
        Long cnt = applyMapper.selectCount(Wrappers.<ClubJoinApply>lambdaQuery()
                .eq(ClubJoinApply::getClubId, clubId)
                .eq(ClubJoinApply::getUserId, userId)
                .eq(ClubJoinApply::getStatus, 0));
        if (cnt > 0) return; // 已有待审申请
        ClubJoinApply apply = new ClubJoinApply();
        apply.setClubId(clubId);
        apply.setUserId(userId);
        apply.setApplyRemark(remark);
        apply.setStatus(0);
        applyMapper.insert(apply);
    }

    private void joinDirect(Long clubId, Long userId) {
        ClubMember m = new ClubMember();
        m.setClubId(clubId);
        m.setUserId(userId);
        m.setClubRole(3);
        m.setStatus(1);
        m.setJoinTime(LocalDateTime.now());
        memberMapper.insert(m);
    }

    /** 团长审核入团申请 */
    @Transactional
    public void auditApply(Long applyId, boolean pass, String remark, Long auditorId) {
        ClubJoinApply apply = applyMapper.selectById(applyId);
        if (apply == null) throw new BusinessException(ErrorCode.APPLY_STATUS_ERROR, "申请不存在");
        if (apply.getStatus() != 0) throw new BusinessException(ErrorCode.APPLY_STATUS_ERROR);
        apply.setStatus(pass ? 1 : 2);
        apply.setAuditRemark(remark);
        apply.setAuditorId(auditorId);
        apply.setAuditTime(LocalDateTime.now());
        applyMapper.updateById(apply);
        if (pass) {
            // 创建成员（若之前退出过则重新激活）
            ClubMember exist = memberMapper.selectOne(Wrappers.<ClubMember>lambdaQuery()
                    .eq(ClubMember::getClubId, apply.getClubId())
                    .eq(ClubMember::getUserId, apply.getUserId()));
            if (exist != null) {
                exist.setStatus(1);
                exist.setJoinTime(LocalDateTime.now());
                memberMapper.updateById(exist);
            } else {
                joinDirect(apply.getClubId(), apply.getUserId());
            }
        }
    }

    public PageResult<ClubJoinApply> pageApplies(Long clubId, long pageNum, long pageSize, Integer status) {
        Page<ClubJoinApply> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<ClubJoinApply>lambdaQuery()
                .eq(ClubJoinApply::getClubId, clubId)
                .orderByDesc(ClubJoinApply::getId);
        if (status != null) w.eq(ClubJoinApply::getStatus, status);
        Page<ClubJoinApply> r = applyMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    /** 成员列表 */
    public PageResult<ClubMember> pageMembers(Long clubId, long pageNum, long pageSize, Long groupId, Integer status, Long userId) {
        Page<ClubMember> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId)
                .orderByAsc(ClubMember::getId);
        if (groupId != null) w.eq(ClubMember::getGroupId, groupId);
        if (status != null) w.eq(ClubMember::getStatus, status);
        if (userId != null) w.eq(ClubMember::getUserId, userId);
        Page<ClubMember> r = memberMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    /** 移除成员 */
    public void remove(Long clubId, Long userId) {
        ClubMember m = getMember(clubId, userId);
        if (m.getClubRole() != null && m.getClubRole() == 1) {
            throw new BusinessException(ErrorCode.CAPTAIN_CONFLICT, "不能移除团长");
        }
        m.setStatus(2); // 已移除
        memberMapper.updateById(m);
    }

    /** 成员主动退出 */
    public void quit(Long clubId, Long userId) {
        ClubMember m = getMember(clubId, userId);
        if (m.getClubRole() != null && m.getClubRole() == 1) {
            throw new BusinessException(ErrorCode.CAPTAIN_CONFLICT, "团长需先转让才能退出");
        }
        m.setStatus(0); // 已退出
        memberMapper.updateById(m);
    }

    /** 设置/取消跑团管理员 */
    public void setRole(Long clubId, Long userId, Integer clubRole) {
        ClubMember m = getMember(clubId, userId);
        if (m.getClubRole() != null && m.getClubRole() == 1) {
            throw new BusinessException(ErrorCode.CAPTAIN_CONFLICT, "团长身份不能变更，请用转让");
        }
        m.setClubRole(clubRole);
        memberMapper.updateById(m);
    }

    /** 转让团长：原团长降为普通成员，新团长升为团长 */
    @Transactional
    public void transferOwner(Long clubId, Long fromUserId, Long toUserId) {
        ClubMember from = getMember(clubId, fromUserId);
        ClubMember to = getMember(clubId, toUserId);
        if (from.getClubRole() == null || from.getClubRole() != 1) {
            throw new BusinessException(ErrorCode.CAPTAIN_CONFLICT, "仅团长可转让");
        }
        from.setClubRole(3);
        to.setClubRole(1);
        memberMapper.updateById(from);
        memberMapper.updateById(to);
    }

    public ClubMember getMember(Long clubId, Long userId) {
        ClubMember m = memberMapper.selectOne(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId).eq(ClubMember::getUserId, userId));
        if (m == null || m.getStatus() == null || m.getStatus() != 1) {
            throw new BusinessException(ErrorCode.NOT_CLUB_MEMBER);
        }
        return m;
    }

    /** 用于控制器按申请做数据范围校验，避免先审核后鉴权 */
    public Long getApplyClubId(Long applyId) {
        ClubJoinApply apply = applyMapper.selectById(applyId);
        if (apply == null) throw new BusinessException(ErrorCode.APPLY_STATUS_ERROR, "申请不存在");
        return apply.getClubId();
    }

    public Long getGroupClubId(Long groupId) {
        ClubGroup group = groupMapper.selectById(groupId);
        if (group == null) throw new BusinessException(ErrorCode.CLUB_NOT_FOUND, "配速分组不存在");
        return group.getClubId();
    }

    // ========== 配速分组 ==========
    public List<ClubGroup> listGroups(Long clubId) {
        return groupMapper.selectList(Wrappers.<ClubGroup>lambdaQuery()
                .eq(ClubGroup::getClubId, clubId).orderByAsc(ClubGroup::getId));
    }

    public Long createGroup(ClubGroup g) {
        groupMapper.insert(g);
        return g.getId();
    }

    public void updateGroup(ClubGroup g) {
        groupMapper.updateById(g);
    }

    /** 删除分组：组内成员转未分组 */
    @Transactional
    public void deleteGroup(Long groupId) {
        memberMapper.update(null, Wrappers.<ClubMember>lambdaUpdate()
                .eq(ClubMember::getGroupId, groupId)
                .set(ClubMember::getGroupId, null));
        groupMapper.deleteById(groupId);
    }

    /** 调整成员分组（单个/批量） */
    public void assignGroup(Long clubId, Long groupId, List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) return;
        memberMapper.update(null, Wrappers.<ClubMember>lambdaUpdate()
                .eq(ClubMember::getClubId, clubId)
                .in(ClubMember::getUserId, userIds)
                .set(ClubMember::getGroupId, groupId));
    }
}
