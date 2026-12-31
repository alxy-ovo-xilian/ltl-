package com.ltl.runclub.module.club.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.module.club.entity.Club;
import com.ltl.runclub.module.club.entity.ClubMember;
import com.ltl.runclub.module.club.mapper.ClubMapper;
import com.ltl.runclub.module.club.mapper.ClubMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * 跑团服务：创建 / 编辑 / 入驻审核 / 查询
 */
@Service
@RequiredArgsConstructor
public class ClubService {

    private final ClubMapper clubMapper;
    private final ClubMemberMapper clubMemberMapper;

    /** 创建跑团（申请入驻），创建人自动成为团长 */
    @Transactional
    public Long create(Club club, Long ownerId) {
        club.setOwnerId(ownerId);
        if (club.getAuditStatus() == null) club.setAuditStatus(0); // 待审
        if (club.getJoinType() == null) club.setJoinType(1);
        clubMapper.insert(club);

        // 创建人成为团长成员
        ClubMember owner = new ClubMember();
        owner.setClubId(club.getId());
        owner.setUserId(ownerId);
        owner.setClubRole(1);
        owner.setStatus(1);
        owner.setJoinTime(java.time.LocalDateTime.now());
        clubMemberMapper.insert(owner);
        return club.getId();
    }

    public void update(Long id, Club club, Long operatorId) {
        Club exist = getOrThrow(id);
        // 非平台管理员只允许团长修改；此处控制器已保证是团长
        club.setId(id);
        club.setOwnerId(exist.getOwnerId());
        clubMapper.updateById(club);
    }

    public PageResult<Club> page(long pageNum, long pageSize, String name, Integer auditStatus) {
        Page<Club> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<Club>lambdaQuery().orderByDesc(Club::getId);
        if (name != null && !name.isBlank()) w.like(Club::getName, name);
        if (auditStatus != null) w.eq(Club::getAuditStatus, auditStatus);
        Page<Club> r = clubMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    /** 入驻审核 */
    public void audit(Long id, boolean pass, String reason) {
        Club club = getOrThrow(id);
        club.setAuditStatus(pass ? 1 : 2);
        club.setAuditReason(reason);
        clubMapper.updateById(club);
    }

    /** 撤销跑团（管理员）：已通过的跑团置为「已撤销」 */
    public void revoke(Long id, String reason) {
        Club club = getOrThrow(id);
        if (club.getAuditStatus() == null || club.getAuditStatus() != 1) {
            throw new BusinessException(ErrorCode.ACTIVITY_STATUS_INVALID);
        }
        club.setAuditStatus(3);
        club.setAuditReason(reason);
        clubMapper.updateById(club);
    }

    /** 切换「入团是否需要审核」（管理员 / 团长均可） */
    public void switchJoinAudit(Long id, Integer joinAudit) {
        if (joinAudit == null || (joinAudit != 0 && joinAudit != 1)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "入团审核开关取值非法");
        }
        Club club = getOrThrow(id);
        club.setJoinAudit(joinAudit);
        clubMapper.updateById(club);
    }

    /** 详情（含成员数） */
    public Map<String, Object> detail(Long id) {
        Club club = getOrThrow(id);
        Long memberCount = clubMemberMapper.selectCount(
                Wrappers.<ClubMember>lambdaQuery()
                        .eq(ClubMember::getClubId, id)
                        .eq(ClubMember::getStatus, 1));
        Map<String, Object> map = new HashMap<>();
        map.put("club", club);
        map.put("memberCount", memberCount);
        return map;
    }

    public Club getOrThrow(Long id) {
        Club club = clubMapper.selectById(id);
        if (club == null) throw new BusinessException(ErrorCode.CLUB_NOT_FOUND);
        return club;
    }
}
