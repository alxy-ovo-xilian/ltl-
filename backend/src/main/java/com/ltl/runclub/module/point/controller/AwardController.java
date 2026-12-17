package com.ltl.runclub.module.point.controller;

import com.ltl.runclub.common.auth.RequireRole;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.point.dto.AwardDTO;
import com.ltl.runclub.module.point.service.PointService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内部自动发分端点（供 M3/M4 模块通过内部 HTTP 调用）。
 * 建议 M3/M4 直接注入 {@link PointService#award} 方法；此端点仅供跨服务调用兜底。
 */
@Tag(name = "内部发分")
@RestController
@RequestMapping("/api/v1/points")
@RequiredArgsConstructor
public class AwardController {

    private final PointService pointService;

    @Operation(summary = "内部自动发分（幂等）")
    @RequireRole({"ADMIN", "CAPTAIN", "CLUB_ADMIN"})
    @PostMapping("/award")
    public Result<Void> award(@RequestBody AwardDTO dto) {
        pointService.award(dto.getClubId(), dto.getUserId(), dto.getBizType(), dto.getBizId(),
                dto.getChangeValue());
        return Result.ok();
    }
}
