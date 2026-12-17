package com.ltl.runclub.module.content.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.module.content.entity.SysMessage;
import com.ltl.runclub.module.content.mapper.SysMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 站内消息服务
 */
@Service
@RequiredArgsConstructor
public class MessageService {

    private final SysMessageMapper sysMessageMapper;

    /** 我的消息（分页，可按已读状态筛选） */
    public PageResult<SysMessage> page(Long receiverId, long pageNum, long pageSize, Integer isRead) {
        Page<SysMessage> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<SysMessage>lambdaQuery()
                .eq(SysMessage::getReceiverId, receiverId)
                .orderByDesc(SysMessage::getId);
        if (isRead != null) w.eq(SysMessage::getIsRead, isRead);
        Page<SysMessage> r = sysMessageMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    /** 标记已读（校验归属） */
    @Transactional
    public void markRead(Long id, Long userId) {
        SysMessage msg = getOrThrow(id);
        if (!userId.equals(msg.getReceiverId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (msg.getIsRead() == null || msg.getIsRead() != 1) {
            msg.setIsRead(1);
            msg.setReadTime(LocalDateTime.now());
            sysMessageMapper.updateById(msg);
        }
    }

    /** 全部已读 */
    @Transactional
    public void readAll(Long userId) {
        sysMessageMapper.update(null, Wrappers.<SysMessage>lambdaUpdate()
                .eq(SysMessage::getReceiverId, userId)
                .eq(SysMessage::getIsRead, 0)
                .set(SysMessage::getIsRead, 1)
                .set(SysMessage::getReadTime, LocalDateTime.now()));
    }

    public SysMessage getOrThrow(Long id) {
        SysMessage msg = sysMessageMapper.selectById(id);
        if (msg == null) throw new BusinessException(ErrorCode.CONTENT_NOT_FOUND, "消息不存在");
        return msg;
    }
}
