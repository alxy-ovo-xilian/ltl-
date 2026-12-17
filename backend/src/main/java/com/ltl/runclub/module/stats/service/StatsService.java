package com.ltl.runclub.module.stats.service;

import com.ltl.runclub.module.activity.mapper.ActivityMapper;
import com.ltl.runclub.module.activity.service.ActivityService;
import com.ltl.runclub.module.club.mapper.ClubMapper;
import com.ltl.runclub.module.stats.mapper.StatsMapper;
import com.ltl.runclub.module.stats.vo.ActivityStatVO;
import com.ltl.runclub.module.stats.vo.ClubStatVO;
import com.ltl.runclub.module.stats.vo.DashboardVO;
import com.ltl.runclub.module.stats.vo.MemberStatVO;
import com.ltl.runclub.module.stats.vo.SignupDetailVO;
import com.ltl.runclub.module.stats.vo.TrendPointVO;
import com.ltl.runclub.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 出勤统计与报表服务（M5）
 * 以聚合查询为主，统计口径见 StatsMapper 注释。
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private final StatsMapper statsMapper;
    private final ActivityMapper activityMapper;
    private final ClubMapper clubMapper;
    private final SysUserMapper sysUserMapper;
    private final ActivityService activityService;

    /** 活动统计列表 */
    public List<ActivityStatVO> activityStats(Long clubId) {
        return statsMapper.listActivityStat(clubId);
    }

    /** 成员统计列表 */
    public List<MemberStatVO> memberStats(Long clubId) {
        return statsMapper.listMemberStat(clubId);
    }

    /** 跑团统计 */
    public ClubStatVO clubStat(Long clubId) {
        return statsMapper.getClubStat(clubId);
    }

    /** 活动明细下钻 */
    public List<SignupDetailVO> activityDetail(Long activityId) {
        return statsMapper.listSignupDetail(activityId);
    }

    /** 平台看板 */
    public DashboardVO dashboard() {
        DashboardVO vo = new DashboardVO();
        vo.setUserCount(sysUserMapper.selectCount(null));
        vo.setClubCount(clubMapper.selectCount(null));
        vo.setActivityCount(activityMapper.selectCount(null));
        vo.setTotalCheckinRate(statsMapper.totalCheckinRate());
        List<TrendPointVO> trend = statsMapper.trendLast7Days();
        vo.setTrend(trend == null ? List.of() : trend);
        return vo;
    }
}
