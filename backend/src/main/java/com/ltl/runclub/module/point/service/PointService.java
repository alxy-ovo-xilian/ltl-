package com.ltl.runclub.module.point.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.module.point.dto.PointRuleDTO;
import com.ltl.runclub.module.point.entity.PointAccount;
import com.ltl.runclub.module.point.entity.PointLog;
import com.ltl.runclub.module.point.entity.PointRule;
import com.ltl.runclub.module.point.mapper.PointAccountMapper;
import com.ltl.runclub.module.point.mapper.PointLogMapper;
import com.ltl.runclub.module.point.mapper.PointRuleMapper;
import com.ltl.runclub.module.point.vo.RankingVO;
import com.ltl.runclub.module.user.entity.SysUser;
import com.ltl.runclub.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 积分服务：规则配置、自动发分、手动加减分、账户、流水、排行榜
 */
@Service
@RequiredArgsConstructor
public class PointService {

    /** 来源：1自动 2手动 */
    private static final int SOURCE_AUTO = 1;
    private static final int SOURCE_MANUAL = 2;
    /** 手动单次加减分上限 */
    private static final int MANUAL_ADJUST_LIMIT = 50;

    private final PointRuleMapper pointRuleMapper;
    private final PointLogMapper pointLogMapper;
    private final PointAccountMapper pointAccountMapper;
    private final SysUserMapper sysUserMapper;

    // ==================== 规则 ====================

    public List<PointRule> listRules(Long clubId) {
        return pointRuleMapper.selectList(Wrappers.<PointRule>lambdaQuery()
                .eq(PointRule::getClubId, clubId)
                .orderByAsc(PointRule::getId));
    }

    public Long createRule(Long clubId, PointRuleDTO dto) {
        PointRule rule = new PointRule();
        rule.setClubId(clubId);
        applyRule(rule, dto);
        pointRuleMapper.insert(rule);
        return rule.getId();
    }

    public void updateRule(Long id, PointRuleDTO dto) {
        PointRule exist = getRuleOrThrow(id);
        PointRule update = new PointRule();
        update.setId(id);
        applyRule(update, dto);
        update.setClubId(exist.getClubId());
        // 保留 version
        update.setVersion(exist.getVersion());
        update.setEffectTime(exist.getEffectTime());
        pointRuleMapper.updateById(update);
    }

    private void applyRule(PointRule rule, PointRuleDTO dto) {
        if (dto.getRuleCode() == null || dto.getRuleCode().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "规则编码不能为空");
        }
        if (dto.getPoints() == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "分值不能为空");
        }
        rule.setRuleCode(dto.getRuleCode());
        rule.setRuleName(dto.getRuleName());
        rule.setPoints(dto.getPoints());
        rule.setDailyLimit(dto.getDailyLimit());
        rule.setSingleLimit(dto.getSingleLimit());
        if (rule.getVersion() == null) {
            rule.setVersion("v1");
        }
        if (rule.getEffectTime() == null) {
            rule.setEffectTime(LocalDateTime.now());
        }
    }

    public PointRule getRuleOrThrow(Long id) {
        PointRule rule = pointRuleMapper.selectById(id);
        if (rule == null) throw new BusinessException(ErrorCode.RULE_NOT_FOUND);
        return rule;
    }

    // ==================== 账户 ====================

    /**
     * 查询账户；不存在则返回一个 balance=0 的默认账户（不落库）
     */
    public PointAccount getAccount(Long clubId, Long userId) {
        PointAccount account = pointAccountMapper.selectOne(Wrappers.<PointAccount>lambdaQuery()
                .eq(PointAccount::getClubId, clubId)
                .eq(PointAccount::getUserId, userId));
        if (account == null) {
            account = new PointAccount();
            account.setClubId(clubId);
            account.setUserId(userId);
            account.setTotalPoint(0);
            account.setBalance(0);
            account.setVersion(0);
        }
        return account;
    }

    /**
     * 汇总某用户在所有跑团的积分（供"我的积分"展示，不依赖跑团上下文）。
     */
    public PointAccount sumAccount(Long userId) {
        List<PointAccount> list = pointAccountMapper.selectList(Wrappers.<PointAccount>lambdaQuery()
                .eq(PointAccount::getUserId, userId));
        PointAccount sum = new PointAccount();
        sum.setUserId(userId);
        int total = 0, balance = 0;
        for (PointAccount a : list) {
            total += a.getTotalPoint() == null ? 0 : a.getTotalPoint();
            balance += a.getBalance() == null ? 0 : a.getBalance();
        }
        sum.setTotalPoint(total);
        sum.setBalance(balance);
        sum.setVersion(0);
        return sum;
    }

    /**
     * 获取或创建账户（不存在则插入，默认 0）
     */
    private PointAccount getOrCreateAccount(Long clubId, Long userId) {
        PointAccount account = pointAccountMapper.selectOne(Wrappers.<PointAccount>lambdaQuery()
                .eq(PointAccount::getClubId, clubId)
                .eq(PointAccount::getUserId, userId));
        if (account == null) {
            account = new PointAccount();
            account.setClubId(clubId);
            account.setUserId(userId);
            account.setTotalPoint(0);
            account.setBalance(0);
            account.setVersion(0);
            pointAccountMapper.insert(account);
        }
        return account;
    }

    // ==================== 自动发分 ====================

    /**
     * 内部自动发分（供 M3 报名 / M4 签到成功后调用）。
     * 幂等键 = bizType + ":" + userId + ":" + bizId，唯一索引兜底；
     * 重复发放抛 DUPLICATE_POINT（调用方也可自行捕获）。
     */
    @Transactional
    public void award(Long clubId, Long userId, String bizType, Long bizId, Integer changeValue) {
        if (clubId == null || userId == null || bizType == null || bizType.isBlank() || bizId == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "发分参数不完整");
        }
        if (changeValue == null || changeValue <= 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "发分分值必须为正数");
        }
        String idempotentKey = bizType + ":" + userId + ":" + bizId;
        Long exists = pointLogMapper.selectCount(Wrappers.<PointLog>lambdaQuery()
                .eq(PointLog::getIdempotentKey, idempotentKey));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_POINT);
        }

        PointAccount account = getOrCreateAccount(clubId, userId);
        int newBalance = account.getBalance() + changeValue;
        int newTotal = (account.getTotalPoint() == null ? 0 : account.getTotalPoint()) + changeValue;

        PointAccount update = new PointAccount();
        update.setId(account.getId());
        update.setBalance(newBalance);
        update.setTotalPoint(newTotal);
        update.setVersion(account.getVersion());
        pointAccountMapper.updateById(update);

        PointLog log = new PointLog();
        log.setClubId(clubId);
        log.setUserId(userId);
        log.setBizType(bizType);
        log.setBizId(bizId);
        log.setChangeValue(changeValue);
        log.setBalanceAfter(newBalance);
        log.setSource(SOURCE_AUTO);
        log.setIdempotentKey(idempotentKey);
        log.setRemark("自动发分:" + bizType);
        pointLogMapper.insert(log);
    }

    // ==================== 手动加减分 ====================

    /**
     * 团长手动加减分：reason 必填；减分后余额不能 <0；单次变动不超过 50。
     */
    @Transactional
    public void adjust(Long clubId, Long userId, Integer changeValue, String remark, Long operatorId) {
        if (userId == null || changeValue == null || changeValue == 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "变动对象与分值不能为空");
        }
        if (remark == null || remark.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "原因(reason)必填");
        }
        if (Math.abs(changeValue) > MANUAL_ADJUST_LIMIT) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "单次加减分不能超过 " + MANUAL_ADJUST_LIMIT);
        }

        PointAccount account = getOrCreateAccount(clubId, userId);
        int newBalance = account.getBalance() + changeValue;
        if (newBalance < 0) {
            throw new BusinessException(ErrorCode.POINT_BALANCE_NEGATIVE);
        }
        // 累计积分只累计正向部分
        int newTotal = account.getTotalPoint() == null ? 0 : account.getTotalPoint();
        if (changeValue > 0) {
            newTotal += changeValue;
        }

        PointAccount update = new PointAccount();
        update.setId(account.getId());
        update.setBalance(newBalance);
        update.setTotalPoint(newTotal);
        update.setVersion(account.getVersion());
        pointAccountMapper.updateById(update);

        PointLog log = new PointLog();
        log.setClubId(clubId);
        log.setUserId(userId);
        log.setBizType("MANUAL");
        log.setChangeValue(changeValue);
        log.setBalanceAfter(newBalance);
        log.setSource(SOURCE_MANUAL);
        log.setOperatorId(operatorId);
        log.setRemark(remark);
        // 手动调整使用时间戳保证唯一，避免唯一索引冲突
        log.setIdempotentKey("MANUAL:" + userId + ":" + System.currentTimeMillis() + ":" + changeValue);
        pointLogMapper.insert(log);
    }

    // ==================== 明细 ====================

    public PageResult<PointLog> pageLogs(Long userId, Long clubId, String bizType,
                                         long pageNum, long pageSize) {
        Page<PointLog> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<PointLog>lambdaQuery()
                .eq(PointLog::getUserId, userId)
                .orderByDesc(PointLog::getId);
        if (clubId != null) w.eq(PointLog::getClubId, clubId);
        if (bizType != null && !bizType.isBlank()) w.eq(PointLog::getBizType, bizType);
        Page<PointLog> r = pointLogMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    // ==================== 排行榜 ====================

    public List<RankingVO> ranking(Long clubId, int topN) {
        List<PointAccount> accounts = pointAccountMapper.selectList(
                Wrappers.<PointAccount>lambdaQuery()
                        .eq(PointAccount::getClubId, clubId)
                        .orderByDesc(PointAccount::getBalance)
                        .last("LIMIT " + Math.max(1, topN)));

        List<RankingVO> result = new ArrayList<>();
        if (accounts.isEmpty()) return result;

        List<Long> userIds = accounts.stream().map(PointAccount::getUserId).collect(Collectors.toList());
        Map<Long, SysUser> userMap = sysUserMapper.selectList(
                        Wrappers.<SysUser>lambdaQuery().in(SysUser::getId, userIds))
                .stream().collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));

        int rank = 1;
        for (PointAccount acc : accounts) {
            RankingVO vo = new RankingVO();
            vo.setUserId(acc.getUserId());
            vo.setClubId(acc.getClubId());
            vo.setBalance(acc.getBalance());
            vo.setTotalPoint(acc.getTotalPoint());
            vo.setRank(rank++);
            SysUser u = userMap.get(acc.getUserId());
            vo.setNickname(u != null ? u.getNickname() : null);
            result.add(vo);
        }
        return result;
    }
}
