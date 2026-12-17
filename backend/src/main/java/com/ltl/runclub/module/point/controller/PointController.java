package com.ltl.runclub.module.point.controller;

import com.ltl.runclub.common.auth.RequireRole;
import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.club.service.ClubAccessService;
import com.ltl.runclub.module.point.dto.PointAdjustDTO;
import com.ltl.runclub.module.point.dto.PointRuleDTO;
import com.ltl.runclub.module.point.entity.PointAccount;
import com.ltl.runclub.module.point.entity.PointLog;
import com.ltl.runclub.module.point.entity.PointRule;
import com.ltl.runclub.module.point.service.PointService;
import com.ltl.runclub.module.point.vo.RankingVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 积分与激励管理
 */
@Tag(name = "积分管理")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PointController {

    private final PointService pointService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "积分规则列表")
    @GetMapping("/clubs/{clubId}/point-rules")
    public Result<List<PointRule>> listRules(@PathVariable Long clubId) {
        clubAccessService.requireMember(clubId);
        return Result.ok(pointService.listRules(clubId));
    }

    @Operation(summary = "配置积分规则")
    @PostMapping("/clubs/{clubId}/point-rules")
    public Result<Long> createRule(@PathVariable Long clubId, @RequestBody PointRuleDTO dto) {
        clubAccessService.requireManager(clubId);
        return Result.ok(pointService.createRule(clubId, dto));
    }

    @Operation(summary = "修改积分规则")
    @PutMapping("/point-rules/{id}")
    public Result<Void> updateRule(@PathVariable Long id, @RequestBody PointRuleDTO dto) {
        PointRule exist = pointService.getRuleOrThrow(id);
        clubAccessService.requireManager(exist.getClubId());
        pointService.updateRule(id, dto);
        return Result.ok();
    }

    @Operation(summary = "我的积分/账户（汇总所有跑团）")
    @GetMapping("/my/points")
    public Result<PointAccount> myPoints() {
        Long userId = UserContext.requireUserId();
        return Result.ok(pointService.sumAccount(userId));
    }

    @Operation(summary = "我的积分明细（不依赖跑团上下文，展示全部）")
    @GetMapping("/my/point-logs")
    public Result<PageResult<PointLog>> myLogs(
            @RequestParam(required = false) String bizType,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        Long userId = UserContext.requireUserId();
        return Result.ok(pointService.pageLogs(userId, null, bizType, pageNum, pageSize));
    }

    @Operation(summary = "团长手动加减分")
    @PostMapping("/clubs/{clubId}/points/adjust")
    public Result<Void> adjust(@PathVariable Long clubId, @RequestBody PointAdjustDTO dto) {
        clubAccessService.requireManager(clubId);
        pointService.adjust(clubId, dto.getUserId(), dto.getChangeValue(), dto.getRemark(),
                UserContext.requireUserId());
        return Result.ok();
    }

    @Operation(summary = "排行榜")
    @GetMapping("/clubs/{clubId}/ranking")
    public Result<List<RankingVO>> ranking(@PathVariable Long clubId,
                                           @RequestParam(defaultValue = "10") int topN) {
        clubAccessService.requireMember(clubId);
        return Result.ok(pointService.ranking(clubId, topN));
    }
}
