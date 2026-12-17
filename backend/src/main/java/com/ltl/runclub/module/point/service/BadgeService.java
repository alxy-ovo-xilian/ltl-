package com.ltl.runclub.module.point.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ltl.runclub.module.point.entity.Badge;
import com.ltl.runclub.module.point.mapper.BadgeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 勋章服务
 */
@Service
@RequiredArgsConstructor
public class BadgeService {

    private final BadgeMapper badgeMapper;

    public List<Badge> listBadges(Long clubId) {
        return badgeMapper.selectList(Wrappers.<Badge>lambdaQuery()
                .eq(Badge::getClubId, clubId)
                .orderByAsc(Badge::getId));
    }
}
