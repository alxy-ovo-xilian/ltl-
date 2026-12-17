package com.ltl.runclub.module.content.controller;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.activity.entity.Activity;
import com.ltl.runclub.module.activity.service.ActivityService;
import com.ltl.runclub.module.club.service.ClubAccessService;
import com.ltl.runclub.module.content.dto.AlbumCreateDTO;
import com.ltl.runclub.module.content.dto.PhotoUploadDTO;
import com.ltl.runclub.module.content.entity.Album;
import com.ltl.runclub.module.content.service.AlbumService;
import com.ltl.runclub.module.content.vo.AlbumDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "活动相册")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AlbumController {

    private final AlbumService albumService;
    private final ActivityService activityService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "创建活动相册（团长）")
    @PostMapping("/activities/{activityId}/albums")
    public Result<Long> create(@PathVariable Long activityId, @RequestBody AlbumCreateDTO dto) {
        Activity activity = activityService.getOrThrow(activityId);
        clubAccessService.requireManager(activity.getClubId());
        return Result.ok(albumService.create(activityId, dto, UserContext.requireUserId()));
    }

    @Operation(summary = "上传照片（团长）")
    @PostMapping("/albums/{id}/photos")
    public Result<Long> uploadPhoto(@PathVariable Long id, @RequestBody PhotoUploadDTO dto) {
        Album album = albumService.getOrThrow(id);
        clubAccessService.requireManager(album.getClubId());
        return Result.ok(albumService.uploadPhoto(id, dto, UserContext.requireUserId()));
    }

    @Operation(summary = "相册详情+照片列表")
    @GetMapping("/albums/{id}")
    public Result<AlbumDetailVO> detail(@PathVariable Long id) {
        Album album = albumService.getOrThrow(id);
        clubAccessService.requireMember(album.getClubId());
        return Result.ok(albumService.detail(id));
    }

    @Operation(summary = "跑团相册列表")
    @GetMapping("/clubs/{clubId}/albums")
    public Result<List<Album>> listByClub(@PathVariable Long clubId) {
        clubAccessService.requireMember(clubId);
        return Result.ok(albumService.listByClub(clubId));
    }

    @Operation(summary = "删除相册（团长）")
    @DeleteMapping("/albums/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Album album = albumService.getOrThrow(id);
        clubAccessService.requireManager(album.getClubId());
        albumService.delete(id);
        return Result.ok();
    }
}
