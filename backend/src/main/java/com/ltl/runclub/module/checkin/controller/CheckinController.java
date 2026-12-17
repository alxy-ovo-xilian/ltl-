package com.ltl.runclub.module.checkin.controller;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.activity.service.ActivityService;
import com.ltl.runclub.module.checkin.dto.CheckinDTO;
import com.ltl.runclub.module.checkin.dto.SupplementDTO;
import com.ltl.runclub.module.checkin.entity.CheckinLog;
import com.ltl.runclub.module.checkin.entity.CheckinRecord;
import com.ltl.runclub.module.checkin.service.CheckinService;
import com.ltl.runclub.module.checkin.vo.CheckinCodeVO;
import com.ltl.runclub.module.club.service.ClubAccessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "二维码签到管理")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CheckinController {

    private final CheckinService checkinService;
    private final ActivityService activityService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "团长生成签到码（可自定义≤15字符，留空则自动生成）")
    @PostMapping("/activities/{id}/checkin-code")
    public Result<CheckinCodeVO> generateCode(@PathVariable Long id,
                                              @RequestParam(required = false) String customCode) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        return Result.ok(checkinService.generateCode(id, UserContext.requireUserId(), customCode));
    }

    @Operation(summary = "跑友扫码签到（需登录，身份取自 JWT，令牌仅作活动签到码防串用）")
    @PostMapping("/checkin")
    public Result<CheckinRecord> checkin(@RequestBody CheckinDTO dto, HttpServletRequest request) {
        return Result.ok(checkinService.checkin(dto, UserContext.requireUserId(), clientIp(request)));
    }

    @Operation(summary = "我的签到状态")
    @GetMapping("/activities/{id}/checkin-status")
    public Result<CheckinRecord> myStatus(@PathVariable Long id) {
        return Result.ok(checkinService.myStatus(id, UserContext.requireUserId()));
    }

    @Operation(summary = "团长查实时签到名单")
    @GetMapping("/activities/{id}/checkins")
    public Result<PageResult<CheckinRecord>> records(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Integer status) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        return Result.ok(checkinService.pageRecords(id, pageNum, pageSize, status));
    }

    @Operation(summary = "团长补签")
    @PostMapping("/activities/{id}/checkins/supplement")
    public Result<CheckinRecord> supplement(@PathVariable Long id, @RequestBody SupplementDTO dto) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        return Result.ok(checkinService.supplement(id, dto.getUserId(), dto.getRemark(),
                UserContext.requireUserId()));
    }

    @Operation(summary = "团长查签到日志")
    @GetMapping("/activities/{id}/checkin-logs")
    public Result<PageResult<CheckinLog>> logs(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Integer result) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        return Result.ok(checkinService.pageLogs(id, pageNum, pageSize, result));
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
