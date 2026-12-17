package com.ltl.runclub.module.content.controller;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.content.entity.SysMessage;
import com.ltl.runclub.module.content.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "站内消息")
@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @Operation(summary = "我的消息")
    @GetMapping
    public Result<PageResult<SysMessage>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Integer isRead) {
        return Result.ok(messageService.page(UserContext.requireUserId(), pageNum, pageSize, isRead));
    }

    @Operation(summary = "标记已读")
    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        messageService.markRead(id, UserContext.requireUserId());
        return Result.ok();
    }

    @Operation(summary = "全部已读")
    @PutMapping("/read-all")
    public Result<Void> readAll() {
        messageService.readAll(UserContext.requireUserId());
        return Result.ok();
    }
}
