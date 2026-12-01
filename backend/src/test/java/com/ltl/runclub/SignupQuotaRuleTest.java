package com.ltl.runclub;

import com.ltl.runclub.module.activity.entity.Activity;
import com.ltl.runclub.module.activity.mapper.ActivityMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 关键规则测试：名额并发防超卖
 * 验证 activityMapper.tryOccupySeat 条件更新在 N 并发下不会超过 quota。
 * 说明：只依赖活动表，不依赖其他模块；使用独立测试跑，断言 enrolled_count <= quota。
 */
@SpringBootTest
class SignupQuotaRuleTest {

    @Autowired
    private ActivityMapper activityMapper;

    private static final String TEST_TITLE = "__UNIT_TEST_防超卖__";

    /** 无论测试成败都清理，避免污染演示库 */
    @AfterEach
    void cleanup() {
        activityMapper.delete(Wrappers.<Activity>lambdaQuery().eq(Activity::getTitle, TEST_TITLE));
    }

    @Test
    void concurrentOccupy_neverExceedQuota() throws InterruptedException {
        int quota = 50;
        int concurrent = 120;
        Activity a = new Activity();
        a.setClubId(1L);
        a.setTypeCode("9");
        a.setTitle(TEST_TITLE);
        a.setStartTime(LocalDateTime.now().plusDays(1));
        a.setEndTime(LocalDateTime.now().plusDays(1).plusHours(1));
        a.setSignDeadline(LocalDateTime.now().plusHours(1));
        a.setQuota(quota);
        a.setEnrolledCount(0);
        a.setStatus(2);
        a.setFeeAmount(BigDecimal.ZERO);
        activityMapper.insert(a);
        assertNotNull(a.getId());

        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(concurrent);
        AtomicInteger success = new AtomicInteger();

        for (int i = 0; i < concurrent; i++) {
            new Thread(() -> {
                try {
                    start.await();
                    int rows = activityMapper.tryOccupySeat(a.getId());
                    if (rows == 1) success.incrementAndGet();
                } catch (InterruptedException ignored) {
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        done.await();

        Activity after = activityMapper.selectById(a.getId());
        System.out.println("并发 " + concurrent + " 抢 " + quota + " 名额 -> 成功=" + success.get()
                + " enrolled_count=" + after.getEnrolledCount());

        assertTrue(after.getEnrolledCount() <= quota, "enrolled_count 不得超过名额(防超卖)");
        assertTrue(success.get() <= quota, "成功占位次数不得超过名额");
    }
}
