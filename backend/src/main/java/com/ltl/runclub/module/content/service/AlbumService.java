package com.ltl.runclub.module.content.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.module.activity.entity.Activity;
import com.ltl.runclub.module.activity.service.ActivityService;
import com.ltl.runclub.module.content.dto.AlbumCreateDTO;
import com.ltl.runclub.module.content.dto.PhotoUploadDTO;
import com.ltl.runclub.module.content.entity.Album;
import com.ltl.runclub.module.content.entity.AlbumPhoto;
import com.ltl.runclub.module.content.mapper.AlbumMapper;
import com.ltl.runclub.module.content.mapper.AlbumPhotoMapper;
import com.ltl.runclub.module.content.vo.AlbumDetailVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 活动相册服务
 */
@Service
@RequiredArgsConstructor
public class AlbumService {

    private final AlbumMapper albumMapper;
    private final AlbumPhotoMapper albumPhotoMapper;
    private final ActivityService activityService;

    /** 团长创建活动相册 */
    @Transactional
    public Long create(Long activityId, AlbumCreateDTO dto, Long createBy) {
        Activity activity = activityService.getOrThrow(activityId);
        Album album = new Album();
        album.setClubId(activity.getClubId());
        album.setActivityId(activityId);
        album.setTitle(dto.getTitle());
        album.setIntro(dto.getIntro());
        album.setCover(dto.getCover());
        album.setVisible(dto.getVisible() == null ? 1 : dto.getVisible());
        album.setCreateBy(createBy);
        albumMapper.insert(album);
        return album.getId();
    }

    /** 上传照片（简化：接收 url） */
    @Transactional
    public Long uploadPhoto(Long albumId, PhotoUploadDTO dto, Long uploaderId) {
        Album album = getOrThrow(albumId);
        if (dto.getUrl() == null || dto.getUrl().isBlank()) {
            throw new BusinessException(ErrorCode.FILE_TYPE_INVALID, "图片地址不能为空");
        }
        AlbumPhoto photo = new AlbumPhoto();
        photo.setAlbumId(albumId);
        photo.setClubId(album.getClubId());
        photo.setUrl(dto.getUrl());
        photo.setSort(0);
        photo.setUploaderId(uploaderId);
        albumPhotoMapper.insert(photo);
        return photo.getId();
    }

    /** 相册详情 + 照片列表 */
    public AlbumDetailVO detail(Long albumId) {
        Album album = getOrThrow(albumId);
        List<AlbumPhoto> photos = albumPhotoMapper.selectList(
                Wrappers.<AlbumPhoto>lambdaQuery()
                        .eq(AlbumPhoto::getAlbumId, albumId)
                        .orderByAsc(AlbumPhoto::getSort)
                        .orderByAsc(AlbumPhoto::getId));
        AlbumDetailVO vo = new AlbumDetailVO();
        vo.setAlbum(album);
        vo.setPhotos(photos);
        return vo;
    }

    /** 跑团相册列表 */
    public List<Album> listByClub(Long clubId) {
        return albumMapper.selectList(Wrappers.<Album>lambdaQuery()
                .eq(Album::getClubId, clubId)
                .orderByDesc(Album::getId));
    }

    /** 逻辑删除相册（照片一并删除） */
    @Transactional
    public void delete(Long albumId) {
        getOrThrow(albumId);
        albumMapper.deleteById(albumId);
        albumPhotoMapper.delete(Wrappers.<AlbumPhoto>lambdaQuery()
                .eq(AlbumPhoto::getAlbumId, albumId));
    }

    public Album getOrThrow(Long id) {
        Album album = albumMapper.selectById(id);
        if (album == null) throw new BusinessException(ErrorCode.CONTENT_NOT_FOUND);
        return album;
    }
}
