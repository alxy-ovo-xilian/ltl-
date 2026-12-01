package com.ltl.runclub.module.club.controller;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.club.dto.ApplyDTO;
import com.ltl.runclub.module.club.dto.AssignGroupDTO;
import com.ltl.runclub.module.club.entity.ClubGroup;
import com.ltl.runclub.module.club.entity.ClubJoinApply;
import com.ltl.runclub.module.club.entity.ClubMember;
import com.ltl.runclub.module.club.service.ClubAccessService;
import com.ltl.runclub.module.club.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "跑团成员与分组")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "提交入团申请/邀请码入团")
    @PostMapping("/clubs/{clubId}/join-apply")
    public Result<Void> apply(@PathVariable Long clubId, @RequestBody ApplyDTO dto) {
        memberService.apply(clubId, UserContext.requireUserId(), dto.getApplyRemark(), dto.getInviteCode());
        return Result.ok();
    }

    @Operation(summary = "入团申请列表")
    @GetMapping("/clubs/{clubId}/join-applies")
    public Result<PageResult<ClubJoinApply>> pageApplies(@PathVariable Long clubId,
                                                         @RequestParam(defaultValue = "1") long pageNum,
                                                         @RequestParam(defaultValue = "10") long pageSize,
                                                         @RequestParam(required = false) Integer status) {
        clubAccessService.requireManager(clubId);
        return Result.ok(memberService.pageApplies(clubId, pageNum, pageSize, status));
    }

    @Operation(summary = "审核入团申请")
    @PutMapping("/join-applies/{id}/audit")
    public Result<Void> auditApply(@PathVariable Long id, @RequestParam boolean pass,
                                   @RequestParam(required = false) String remark) {
        clubAccessService.requireManager(memberService.getApplyClubId(id));
        memberService.auditApply(id, pass, remark, UserContext.requireUserId());
        return Result.ok();
    }

    @Operation(summary = "成员列表")
    @GetMapping("/clubs/{clubId}/members")
    public Result<PageResult<ClubMember>> pageMembers(@PathVariable Long clubId,
                                                      @RequestParam(defaultValue = "1") long pageNum,
                                                      @RequestParam(defaultValue = "10") long pageSize,
                                                      @RequestParam(required = false) Long groupId,
                                                      @RequestParam(required = false) Integer status) {
        clubAccessService.requireMember(clubId);
        return Result.ok(memberService.pageMembers(clubId, pageNum, pageSize, groupId, status, null));
    }

    @Operation(summary = "移除成员")
    @DeleteMapping("/clubs/{clubId}/members/{userId}")
    public Result<Void> remove(@PathVariable Long clubId, @PathVariable Long userId) {
        clubAccessService.requireManager(clubId);
        memberService.remove(clubId, userId);
        return Result.ok();
    }

    @Operation(summary = "成员主动退出")
    @DeleteMapping("/clubs/{clubId}/members/me")
    public Result<Void> quit(@PathVariable Long clubId) {
        clubAccessService.requireMember(clubId);
        memberService.quit(clubId, UserContext.requireUserId());
        return Result.ok();
    }

    @Operation(summary = "设置/取消跑团管理员")
    @PutMapping("/clubs/{clubId}/members/{userId}/role")
    public Result<Void> setRole(@PathVariable Long clubId, @PathVariable Long userId,
                                @RequestParam Integer clubRole) {
        clubAccessService.requireManager(clubId);
        memberService.setRole(clubId, userId, clubRole);
        return Result.ok();
    }

    @Operation(summary = "转让团长")
    @PutMapping("/clubs/{clubId}/owner/transfer")
    public Result<Void> transfer(@PathVariable Long clubId, @RequestParam Long toUserId) {
        clubAccessService.requireOwner(clubId);
        memberService.transferOwner(clubId, UserContext.requireUserId(), toUserId);
        return Result.ok();
    }

    @Operation(summary = "分组列表")
    @GetMapping("/clubs/{clubId}/groups")
    public Result<List<ClubGroup>> listGroups(@PathVariable Long clubId) {
        clubAccessService.requireMember(clubId);
        return Result.ok(memberService.listGroups(clubId));
    }

    @Operation(summary = "新建分组")
    @PostMapping("/clubs/{clubId}/groups")
    public Result<Long> createGroup(@PathVariable Long clubId, @RequestBody ClubGroup g) {
        clubAccessService.requireManager(clubId);
        g.setClubId(clubId);
        return Result.ok(memberService.createGroup(g));
    }

    @Operation(summary = "修改分组")
    @PutMapping("/groups/{id}")
    public Result<Void> updateGroup(@PathVariable Long id, @RequestBody ClubGroup g) {
        clubAccessService.requireManager(memberService.getGroupClubId(id));
        g.setId(id);
        memberService.updateGroup(g);
        return Result.ok();
    }

    @Operation(summary = "删除分组")
    @DeleteMapping("/groups/{id}")
    public Result<Void> deleteGroup(@PathVariable Long id) {
        clubAccessService.requireManager(memberService.getGroupClubId(id));
        memberService.deleteGroup(id);
        return Result.ok();
    }

    @Operation(summary = "调整成员所属分组")
    @PutMapping("/groups/{id}/members")
    public Result<Void> assignGroup(@PathVariable Long id, @RequestBody AssignGroupDTO dto,
                                    @RequestParam Long clubId) {
        clubAccessService.requireManager(clubId);
        memberService.assignGroup(clubId, id, dto.getUserIds());
        return Result.ok();
    }
}
