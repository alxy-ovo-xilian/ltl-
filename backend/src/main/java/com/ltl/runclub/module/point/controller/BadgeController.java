package com.ltl.runclub.module.point.controller;

import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.club.service.ClubAccessService;
import com.ltl.runclub.module.point.entity.Badge;
import com.ltl.runclub.module.point.service.BadgeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 勋章管理
 */
@Tag(name = "勋章管理")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BadgeController {

    private final BadgeService badgeService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "勋章列表")
    @GetMapping("/clubs/{clubId}/badges")
    public Result<List<Badge>> listBadges(@PathVariable Long clubId) {
        clubAccessService.requireMember(clubId);
        return Result.ok(badgeService.listBadges(clubId));
    }
}
