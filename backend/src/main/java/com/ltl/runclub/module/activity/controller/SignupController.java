package com.ltl.runclub.module.activity.controller;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.activity.dto.SignupDTO;
import com.ltl.runclub.module.activity.entity.ActivitySignup;
import com.ltl.runclub.module.activity.service.SignupService;
import com.ltl.runclub.module.activity.service.ActivityService;
import com.ltl.runclub.module.club.service.ClubAccessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "报名管理")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SignupController {

    private final SignupService signupService;
    private final ActivityService activityService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "报名（名额满自动转候补）")
    @PostMapping("/activities/{id}/signup")
    public Result<Long> signup(@PathVariable Long id, @RequestBody SignupDTO dto) {
        try {
            Long signupId = signupService.signup(id, UserContext.requireUserId(),
                    dto.getGroupId(), dto.getEmergencyName(), dto.getEmergencyPhone(), 1);
            return Result.ok(signupId);
        } catch (BusinessException e) {
            // 名额满：自动加入候补，友好提示
            if (e.getCode() == ErrorCode.QUOTA_FULL.getCode()) {
                signupService.joinWaitlist(id, UserContext.requireUserId(), dto.getGroupId());
                throw new BusinessException(ErrorCode.QUOTA_FULL, "名额已满，已加入候补队列");
            }
            throw e;
        }
    }

    @Operation(summary = "取消报名（自助）")
    @DeleteMapping("/activities/{id}/signup")
    public Result<Void> cancel(@PathVariable Long id) {
        signupService.cancel(id, UserContext.requireUserId(), false);
        return Result.ok();
    }

    @Operation(summary = "我的报名")
    @GetMapping("/my/signups")
    public Result<PageResult<ActivitySignup>> mySignups(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(signupService.mySignups(UserContext.requireUserId(), pageNum, pageSize));
    }

    @Operation(summary = "报名名单（团长）")
    @GetMapping("/activities/{id}/signups")
    public Result<PageResult<ActivitySignup>> signups(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long groupId) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        return Result.ok(signupService.pageSignups(id, pageNum, pageSize, status, groupId));
    }

    @Operation(summary = "移除报名（团长）")
    @DeleteMapping("/activities/{id}/signups/{userId}")
    public Result<Void> removeByCaptain(@PathVariable Long id, @PathVariable Long userId) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        signupService.cancel(id, userId, true);
        return Result.ok();
    }
}
