package com.ltl.runclub.module.stats.controller;

import com.ltl.runclub.common.auth.RequireRole;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.activity.service.ActivityService;
import com.ltl.runclub.module.club.service.ClubAccessService;
import com.ltl.runclub.module.stats.service.StatsService;
import com.ltl.runclub.module.stats.vo.ActivityStatVO;
import com.ltl.runclub.module.stats.vo.ClubStatVO;
import com.ltl.runclub.module.stats.vo.DashboardVO;
import com.ltl.runclub.module.stats.vo.MemberStatVO;
import com.ltl.runclub.module.stats.vo.SignupDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 出勤统计与报表（M5）
 */
@Tag(name = "出勤统计与报表")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;
    private final ClubAccessService clubAccessService;
    private final ActivityService activityService;

    @Operation(summary = "活动统计（团长/管理员）")
    @GetMapping("/clubs/{clubId}/stats/activities")
    public Result<List<ActivityStatVO>> activities(@PathVariable Long clubId) {
        clubAccessService.requireManager(clubId);
        return Result.ok(statsService.activityStats(clubId));
    }

    @Operation(summary = "成员统计（团长/管理员）")
    @GetMapping("/clubs/{clubId}/stats/members")
    public Result<List<MemberStatVO>> members(@PathVariable Long clubId) {
        clubAccessService.requireManager(clubId);
        return Result.ok(statsService.memberStats(clubId));
    }

    @Operation(summary = "跑团统计（团长/管理员）")
    @GetMapping("/clubs/{clubId}/stats/club")
    public Result<ClubStatVO> club(@PathVariable Long clubId) {
        clubAccessService.requireManager(clubId);
        return Result.ok(statsService.clubStat(clubId));
    }

    @Operation(summary = "活动明细下钻（团长/管理员）")
    @GetMapping("/activities/{id}/stats/detail")
    public Result<List<SignupDetailVO>> activityDetail(@PathVariable Long id) {
        Long clubId = activityService.getOrThrow(id).getClubId();
        clubAccessService.requireManager(clubId);
        return Result.ok(statsService.activityDetail(id));
    }

    @Operation(summary = "平台看板（平台管理员）")
    @RequireRole("ADMIN")
    @GetMapping("/admin/dashboard")
    public Result<DashboardVO> dashboard() {
        return Result.ok(statsService.dashboard());
    }
}
