package com.ltl.runclub.module.activity.controller;

import com.ltl.runclub.common.auth.RequireRole;
import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.activity.dto.ActivityCreateDTO;
import com.ltl.runclub.module.activity.entity.Activity;
import com.ltl.runclub.module.activity.entity.ActivityGroup;
import com.ltl.runclub.module.activity.service.ActivityService;
import com.ltl.runclub.module.activity.service.SignupService;
import com.ltl.runclub.module.club.service.ClubAccessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "活动管理")
@RestController
@RequestMapping("/api/v1/activities")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;
    private final SignupService signupService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "发布活动（草稿）")
    @PostMapping
    public Result<Long> create(@RequestBody ActivityCreateDTO dto) {
        clubAccessService.requireManager(dto.getActivity().getClubId());
        return Result.ok(activityService.create(dto.getActivity(), dto.getGroupQuotas(), UserContext.requireUserId()));
    }

    @Operation(summary = "编辑活动")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ActivityCreateDTO dto) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        activityService.update(id, dto.getActivity(), dto.getGroupQuotas());
        return Result.ok();
    }

    @Operation(summary = "提交审核")
    @PostMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Long id) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        activityService.submit(id);
        return Result.ok();
    }

    @Operation(summary = "活动审核（管理员）")
    @RequireRole("ADMIN")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @RequestParam boolean pass,
                              @RequestParam(required = false) String remark) {
        activityService.audit(id, pass, remark);
        return Result.ok();
    }

    @Operation(summary = "取消活动")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        clubAccessService.requireManager(activityService.getOrThrow(id).getClubId());
        activityService.cancel(id);
        signupService.cancelByActivity(id);
        return Result.ok();
    }

    @Operation(summary = "活动列表")
    @GetMapping
    public Result<PageResult<Activity>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Long clubId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(activityService.page(pageNum, pageSize, clubId, status, keyword));
    }

    @Operation(summary = "活动详情")
    @GetMapping("/{id}")
    public Result<Activity> detail(@PathVariable Long id) {
        return Result.ok(activityService.detail(id));
    }

    @Operation(summary = "活动分组列表")
    @GetMapping("/{id}/groups")
    public Result<List<ActivityGroup>> groups(@PathVariable Long id) {
        return Result.ok(activityService.listGroups(id));
    }
}
