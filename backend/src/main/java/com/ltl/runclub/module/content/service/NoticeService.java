package com.ltl.runclub.module.content.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.module.content.dto.NoticeCreateDTO;
import com.ltl.runclub.module.content.entity.Notice;
import com.ltl.runclub.module.content.mapper.NoticeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 跑团公告服务
 */
@Service
@RequiredArgsConstructor
public class NoticeService {

    private final NoticeMapper noticeMapper;

    /** 发布公告 */
    public Long publish(Long clubId, NoticeCreateDTO dto, Long createBy) {
        Notice notice = new Notice();
        notice.setClubId(clubId);
        notice.setTitle(dto.getTitle());
        notice.setContent(dto.getContent());
        notice.setCover(dto.getCover());
        notice.setTopFlag(dto.getTopFlag() == null ? 0 : dto.getTopFlag());
        notice.setVisible(dto.getVisible() == null ? 1 : dto.getVisible());
        notice.setStatus(1);
        notice.setPublishTime(LocalDateTime.now());
        notice.setCreateBy(createBy);
        noticeMapper.insert(notice);
        return notice.getId();
    }

    /** 公告列表：置顶在前，按 publish_time 倒序 */
    public List<Notice> listByClub(Long clubId) {
        return noticeMapper.selectList(Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getClubId, clubId)
                .orderByDesc(Notice::getTopFlag)
                .orderByDesc(Notice::getPublishTime)
                .orderByDesc(Notice::getId));
    }

    /** 撤回公告：status=0 */
    public void withdraw(Long id) {
        Notice notice = getOrThrow(id);
        notice.setStatus(0);
        noticeMapper.updateById(notice);
    }

    /** 逻辑删除公告 */
    public void delete(Long id) {
        getOrThrow(id);
        noticeMapper.deleteById(id);
    }

    public Notice getOrThrow(Long id) {
        Notice notice = noticeMapper.selectById(id);
        if (notice == null) throw new BusinessException(ErrorCode.CONTENT_NOT_FOUND);
        return notice;
    }
}
