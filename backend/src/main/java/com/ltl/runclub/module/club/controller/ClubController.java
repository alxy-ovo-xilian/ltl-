package com.ltl.runclub.module.club.controller;

import com.ltl.runclub.common.auth.RequireRole;
import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.club.entity.Club;
import com.ltl.runclub.module.club.service.ClubAccessService;
import com.ltl.runclub.module.club.service.ClubService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "跑团管理")
@RestController
@RequestMapping("/api/v1/clubs")
@RequiredArgsConstructor
public class ClubController {

    private final ClubService clubService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "创建/申请入驻跑团")
    @PostMapping
    public Result<Long> create(@RequestBody Club club) {
        Long userId = UserContext.requireUserId();
        return Result.ok(clubService.create(club, userId));
    }

    @Operation(summary = "跑团列表/搜索")
    @GetMapping
    public Result<PageResult<Club>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer auditStatus) {
        return Result.ok(clubService.page(pageNum, pageSize, name, auditStatus));
    }

    @Operation(summary = "跑团详情")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(clubService.detail(id));
    }

    @Operation(summary = "编辑跑团信息")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Club club) {
        // 校验团长
        clubAccessService.requireManager(id);
        clubService.update(id, club, UserContext.requireUserId());
        return Result.ok();
    }

    @Operation(summary = "跑团入驻审核（管理员）")
    @RequireRole("ADMIN")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id,
                              @RequestParam boolean pass,
                              @RequestParam(required = false) String reason) {
        clubService.audit(id, pass, reason);
        return Result.ok();
    }

    @Operation(summary = "撤销跑团（管理员）")
    @RequireRole("ADMIN")
    @PutMapping("/{id}/revoke")
    public Result<Void> revoke(@PathVariable Long id,
                               @RequestParam(required = false) String reason) {
        clubService.revoke(id, reason);
        return Result.ok();
    }

    @Operation(summary = "切换入团审核开关（管理员/团长）")
    @PutMapping("/{id}/join-audit")
    public Result<Void> switchJoinAudit(@PathVariable Long id,
                                        @RequestParam Integer joinAudit) {
        clubAccessService.requireManager(id);
        clubService.switchJoinAudit(id, joinAudit);
        return Result.ok();
    }
}
