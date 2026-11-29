package com.ltl.runclub.module.activity.task;

import com.ltl.runclub.module.activity.mapper.ActivityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 活动状态自动流转定时任务
 * 报名中(2) → 报名截止(3) → 进行中(4) → 已结束(5)
 * 每分钟执行一次
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ActivityStatusTask {

    private final ActivityMapper activityMapper;

    @Scheduled(cron = "0 * * * * ?")
    public void advanceStatus() {
        int c1 = activityMapper.advanceToSignupClosed();
        int c2 = activityMapper.advanceToInProgress();
        int c3 = activityMapper.advanceToFinished();
        if (c1 + c2 + c3 > 0) {
            log.info("活动状态自动流转：报名截止+{}, 进行中+{}, 已结束+{}", c1, c2, c3);
        }
    }
}
