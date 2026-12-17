package com.ltl.runclub.module.content.controller;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.club.service.ClubAccessService;
import com.ltl.runclub.module.content.dto.NoticeCreateDTO;
import com.ltl.runclub.module.content.entity.Notice;
import com.ltl.runclub.module.content.service.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "跑团公告")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "发布公告（团长）")
    @PostMapping("/clubs/{clubId}/notices")
    public Result<Long> publish(@PathVariable Long clubId, @RequestBody NoticeCreateDTO dto) {
        clubAccessService.requireManager(clubId);
        return Result.ok(noticeService.publish(clubId, dto, UserContext.requireUserId()));
    }

    @Operation(summary = "公告列表")
    @GetMapping("/clubs/{clubId}/notices")
    public Result<List<Notice>> listByClub(@PathVariable Long clubId) {
        clubAccessService.requireMember(clubId);
        return Result.ok(noticeService.listByClub(clubId));
    }

    @Operation(summary = "撤回公告（团长）")
    @PutMapping("/notices/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id) {
        Notice notice = noticeService.getOrThrow(id);
        clubAccessService.requireManager(notice.getClubId());
        noticeService.withdraw(id);
        return Result.ok();
    }

    @Operation(summary = "删除公告（团长或平台管理员）")
    @DeleteMapping("/notices/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Notice notice = noticeService.getOrThrow(id);
        if (!UserContext.require().getRoles().contains("ADMIN")) {
            clubAccessService.requireManager(notice.getClubId());
        }
        noticeService.delete(id);
        return Result.ok();
    }
}
