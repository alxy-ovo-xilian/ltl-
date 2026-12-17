package com.ltl.runclub.module.checkin.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.module.activity.entity.Activity;
import com.ltl.runclub.module.activity.entity.ActivitySignup;
import com.ltl.runclub.module.activity.mapper.ActivitySignupMapper;
import com.ltl.runclub.module.activity.service.ActivityService;
import com.ltl.runclub.module.checkin.dto.CheckinDTO;
import com.ltl.runclub.module.checkin.entity.CheckinCode;
import com.ltl.runclub.module.checkin.entity.CheckinLog;
import com.ltl.runclub.module.checkin.entity.CheckinRecord;
import com.ltl.runclub.module.checkin.mapper.CheckinCodeMapper;
import com.ltl.runclub.module.checkin.mapper.CheckinLogMapper;
import com.ltl.runclub.module.checkin.mapper.CheckinRecordMapper;
import com.ltl.runclub.module.checkin.vo.CheckinCodeVO;
import com.ltl.runclub.module.point.service.PointService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;

/**
 * 签到服务：签到码生成 / 扫码签到 / 补签 / 查询
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckinService {

    private final CheckinCodeMapper checkinCodeMapper;
    private final CheckinRecordMapper checkinRecordMapper;
    private final CheckinLogMapper checkinLogMapper;
    private final ActivityService activityService;
    private final ActivitySignupMapper signupMapper;
    private final PointService pointService;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    // ==================== 生成签到码 ====================

    /**
     * 团长生成签到码：可自定义（≤15字符）或系统自动生成 8 位短码。
     * 二维码内容即该签到码本身；SHA-256 摘要入库，返回明文码与过期时间。
     * expire_time = 活动结束时间 + 宽限（宽限默认取 signWindowAfter 分钟，与签到窗口一致）。
     */
    @Transactional
    public CheckinCodeVO generateCode(Long activityId, Long operatorId, String customCode) {
        Activity activity = activityService.getOrThrow(activityId);

        // 自定义码：团长输入则校验并采用；否则自动生成短码
        String code;
        if (customCode != null && !customCode.isBlank()) {
            code = customCode.trim();
            if (code.length() > 15) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "签到码不能超过15个字符");
            }
        } else {
            code = randomShortCode();
        }

        // 同活动内签到码不重复（含历史失效码，避免混淆）
        Long dup = checkinCodeMapper.selectCount(Wrappers.<CheckinCode>lambdaQuery()
                .eq(CheckinCode::getActivityId, activityId)
                .eq(CheckinCode::getCodeToken, code));
        if (dup > 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该签到码已被使用，请换一个");
        }

        String hash = sha256Hex(code);
        LocalDateTime expire = activity.getEndTime() != null
                ? activity.getEndTime().plusMinutes(Math.max(activity.getSignWindowAfter() == null ? 0 : activity.getSignWindowAfter(), 30))
                : LocalDateTime.now().plusMinutes(30);

        // 使旧码失效，保证同活动仅一个有效码
        checkinCodeMapper.update(null, Wrappers.<CheckinCode>lambdaUpdate()
                .eq(CheckinCode::getActivityId, activityId)
                .eq(CheckinCode::getStatus, 1)
                .set(CheckinCode::getStatus, 0));

        CheckinCode entity = new CheckinCode();
        entity.setActivityId(activityId);
        entity.setCodeToken(code);
        entity.setTokenHash(hash);
        entity.setExpireTime(expire);
        entity.setStatus(1);
        entity.setCreateBy(operatorId);
        checkinCodeMapper.insert(entity);

        return new CheckinCodeVO(code, expire);
    }

    // ==================== 扫码签到 ====================

    /**
     * 跑友扫码签到（需 JWT 登录，身份来自 UserContext）。
     * 无论成功失败都写 checkin_log。
     */
    @Transactional
    public CheckinRecord checkin(CheckinDTO dto, Long userId, String ip) {
        Long activityId = dto.getActivityId();
        String token = dto.getToken();

        // ① 校验令牌：按 code_token 匹配、status=1、未过期
        CheckinCode code = checkinCodeMapper.selectOne(Wrappers.<CheckinCode>lambdaQuery()
                .eq(CheckinCode::getCodeToken, token)
                .eq(CheckinCode::getStatus, 1)
                .orderByDesc(CheckinCode::getId)
                .last("LIMIT 1"));
        if (code == null || code.getExpireTime() == null || LocalDateTime.now().isAfter(code.getExpireTime())) {
            writeLog(activityId, userId, sha256Hex(token), 4, ErrorCode.TOKEN_EXPIRED.getMessage(),
                    ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), null);
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
        // 令牌所属活动需与入参一致（防串码）
        if (!code.getActivityId().equals(activityId)) {
            writeLog(activityId, userId, sha256Hex(token), 4, ErrorCode.TOKEN_EXPIRED.getMessage(),
                    ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), null);
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED, "签到码与活动不匹配");
        }

        // ② 校验活动存在且状态允许（进行中/报名中后段/报名截止）
        Activity activity = activityService.getOrThrow(activityId);
        if (!isStatusAllowed(activity.getStatus())) {
            writeLog(activityId, userId, sha256Hex(token), 3, ErrorCode.ACTIVITY_STATUS_INVALID.getMessage(),
                    ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), null);
            throw new BusinessException(ErrorCode.ACTIVITY_STATUS_INVALID, "活动当前状态不允许签到");
        }

        LocalDateTime now = LocalDateTime.now();
        int windowBefore = activity.getSignWindowBefore() == null ? 30 : activity.getSignWindowBefore();
        int windowAfter = activity.getSignWindowAfter() == null ? 30 : activity.getSignWindowAfter();
        LocalDateTime windowStart = activity.getStartTime().minusMinutes(windowBefore);
        LocalDateTime windowEnd = activity.getStartTime().plusMinutes(windowAfter);

        // ③ 时间窗口校验
        if (now.isBefore(windowStart)) {
            writeLog(activityId, userId, sha256Hex(token), 4, ErrorCode.WINDOW_NOT_OPEN.getMessage(),
                    ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), null);
            throw new BusinessException(ErrorCode.WINDOW_NOT_OPEN);
        }
        if (now.isAfter(windowEnd)) {
            writeLog(activityId, userId, sha256Hex(token), 5, ErrorCode.WINDOW_CLOSED.getMessage(),
                    ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), null);
            throw new BusinessException(ErrorCode.WINDOW_CLOSED);
        }
        boolean late = now.isAfter(activity.getStartTime());

        // ④ 校验已报名
        ActivitySignup signup = signupMapper.selectOne(Wrappers.<ActivitySignup>lambdaQuery()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq(ActivitySignup::getUserId, userId)
                .eq(ActivitySignup::getStatus, 1)
                .last("LIMIT 1"));
        if (signup == null) {
            writeLog(activityId, userId, sha256Hex(token), 3, ErrorCode.NOT_SIGNED_UP.getMessage(),
                    ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), null);
            throw new BusinessException(ErrorCode.NOT_SIGNED_UP);
        }

        // ⑤ 重复签到预判（最终靠唯一索引 uk_activity_user 兜底）
        Long exists = checkinRecordMapper.selectCount(Wrappers.<CheckinRecord>lambdaQuery()
                .eq(CheckinRecord::getActivityId, activityId)
                .eq(CheckinRecord::getUserId, userId));
        if (exists > 0) {
            writeLog(activityId, userId, sha256Hex(token), 6, ErrorCode.DUPLICATE_CHECKIN.getMessage(),
                    ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), null);
            throw new BusinessException(ErrorCode.DUPLICATE_CHECKIN);
        }

        // ⑥ 写签到记录 + 更新报名状态为已签到
        CheckinRecord record = new CheckinRecord();
        record.setActivityId(activityId);
        record.setUserId(userId);
        record.setSignupId(signup.getId());
        record.setCheckinTime(now);
        record.setStatus(late ? 2 : 1);
        record.setSource(1);
        record.setLongitude(dto.getLongitude());
        record.setLatitude(dto.getLatitude());
        record.setDistance(calcDistance(activity, dto));
        record.setDeviceId(dto.getDeviceId());
        try {
            checkinRecordMapper.insert(record);
        } catch (DuplicateKeyException e) {
            writeLog(activityId, userId, sha256Hex(token), 6, ErrorCode.DUPLICATE_CHECKIN.getMessage(),
                    ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), null);
            throw new BusinessException(ErrorCode.DUPLICATE_CHECKIN);
        }

        signup.setStatus(2);
        signupMapper.updateById(signup);

        // 签到成功发积分（弱一致：失败不阻塞、不回滚签到主流程；补签另行处理）
        try {
            pointService.award(activity.getClubId(), userId, "CHECKIN", record.getId(), 5);
        } catch (Exception e) {
            log.warn("签到成功发积分失败(不影响签到): activity={}, user={}", activityId, userId, e);
        }

        // ⑦ 写成功日志
        writeLog(activityId, userId, sha256Hex(token), late ? 2 : 1,
                late ? "签到成功(迟到)" : "签到成功",
                ip, dto.getDeviceId(), dto.getLongitude(), dto.getLatitude(), record.getDistance());
        return record;
    }

    // ==================== 我的签到状态 ====================

    public CheckinRecord myStatus(Long activityId, Long userId) {
        return checkinRecordMapper.selectOne(Wrappers.<CheckinRecord>lambdaQuery()
                .eq(CheckinRecord::getActivityId, activityId)
                .eq(CheckinRecord::getUserId, userId)
                .last("LIMIT 1"));
    }

    // ==================== 团长查签到名单 ====================

    public PageResult<CheckinRecord> pageRecords(Long activityId, long pageNum, long pageSize, Integer status) {
        Page<CheckinRecord> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<CheckinRecord>lambdaQuery()
                .eq(CheckinRecord::getActivityId, activityId)
                .orderByAsc(CheckinRecord::getCheckinTime);
        if (status != null) w.eq(CheckinRecord::getStatus, status);
        Page<CheckinRecord> r = checkinRecordMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    // ==================== 团长补签 ====================

    @Transactional
    public CheckinRecord supplement(Long activityId, Long userId, String remark, Long operatorId) {
        Activity activity = activityService.getOrThrow(activityId);
        if (remark == null || remark.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "补签理由不能为空");
        }
        // 不能覆盖已有有效签到（uk 冲突也兜底报 SUPPLEMENT_CONFLICT）
        Long exists = checkinRecordMapper.selectCount(Wrappers.<CheckinRecord>lambdaQuery()
                .eq(CheckinRecord::getActivityId, activityId)
                .eq(CheckinRecord::getUserId, userId)
                .ne(CheckinRecord::getStatus, 4));
        if (exists > 0) {
            throw new BusinessException(ErrorCode.SUPPLEMENT_CONFLICT);
        }

        ActivitySignup signup = signupMapper.selectOne(Wrappers.<ActivitySignup>lambdaQuery()
                .eq(ActivitySignup::getActivityId, activityId)
                .eq(ActivitySignup::getUserId, userId)
                .last("LIMIT 1"));

        CheckinRecord record = new CheckinRecord();
        record.setActivityId(activityId);
        record.setUserId(userId);
        record.setSignupId(signup != null ? signup.getId() : null);
        record.setCheckinTime(LocalDateTime.now());
        record.setStatus(1);
        record.setSource(2);
        record.setRemark(remark);
        record.setOperatorId(operatorId);
        try {
            checkinRecordMapper.insert(record);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.SUPPLEMENT_CONFLICT);
        }

        if (signup != null && signup.getStatus() != null && signup.getStatus() == 1) {
            signup.setStatus(2);
            signupMapper.updateById(signup);
        }
        // 补签也发积分（分值更低，弱一致）
        try {
            pointService.award(activity.getClubId(), userId, "CHECKIN", record.getId(), 2);
        } catch (Exception e) {
            log.warn("补签发积分失败(不影响补签): activity={}, user={}", activityId, userId, e);
        }
        return record;
    }

    // ==================== 团长查签到日志 ====================

    public PageResult<CheckinLog> pageLogs(Long activityId, long pageNum, long pageSize, Integer result) {
        Page<CheckinLog> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<CheckinLog>lambdaQuery()
                .eq(CheckinLog::getActivityId, activityId)
                .orderByDesc(CheckinLog::getId);
        if (result != null) w.eq(CheckinLog::getResult, result);
        Page<CheckinLog> r = checkinLogMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    // ==================== 内部工具 ====================

    private boolean isStatusAllowed(Integer status) {
        // 2报名中 3报名截止 4进行中
        return status != null && (status == 2 || status == 3 || status == 4);
    }

    /** 自动生成 8 位短签到码（数字+大写字母，去除易混淆的 0/O/1/I） */
    private String randomShortCode() {
        final String CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(CHARS.charAt(SECURE_RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private void writeLog(Long activityId, Long userId, String tokenDigest, Integer result, String msg,
                          String ip, String deviceId, java.math.BigDecimal longitude,
                          java.math.BigDecimal latitude, Integer distance) {
        CheckinLog logEntry = new CheckinLog();
        logEntry.setActivityId(activityId);
        logEntry.setUserId(userId);
        logEntry.setTokenDigest(tokenDigest);
        logEntry.setResult(result);
        logEntry.setResultMsg(msg);
        logEntry.setIp(ip);
        logEntry.setDeviceId(deviceId);
        logEntry.setLongitude(longitude);
        logEntry.setLatitude(latitude);
        logEntry.setDistance(distance);
        checkinLogMapper.insert(logEntry);
    }

    /** 计算与活动集合点距离（米），定位缺失或活动无坐标时返回 null（不阻断签到） */
    private Integer calcDistance(Activity activity, CheckinDTO dto) {
        if (activity.getLongitude() == null || activity.getLatitude() == null
                || dto.getLongitude() == null || dto.getLatitude() == null) {
            return null;
        }
        double lon1 = activity.getLongitude().doubleValue();
        double lat1 = activity.getLatitude().doubleValue();
        double lon2 = dto.getLongitude().doubleValue();
        double lat2 = dto.getLatitude().doubleValue();
        // Haversine 公式
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return (int) Math.round(6371000 * c);
    }
}
