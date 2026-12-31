package com.ltl.runclub.common.result;

import lombok.Getter;

/**
 * 业务错误码（分段）
 * 1000-1999 通用；2000-2999 用户权限；3000-3999 跑团成员；
 * 4000-4999 活动报名；5000-5999 签到；6000-6999 费用；
 * 7000-7999 积分；8000-8999 内容
 * 注意：401 未登录、403 无权限 使用 HTTP 状态码（见 GlobalExceptionHandler / 拦截器），
 *      这里仅给出对应业务码用于 body。
 */
@Getter
public enum ErrorCode {

    // 通用 1000-1999
    SUCCESS(0, "success"),
    PARAM_ERROR(1001, "参数错误"),
    UNKNOWN_ERROR(1999, "系统异常"),

    // 用户权限 2000-2999
    LOGIN_FAILED(2001, "用户名或密码错误"),
    ACCOUNT_DISABLED(2002, "账号已禁用或注销"),
    UNAUTHORIZED(2001, "未登录或登录已过期"),
    FORBIDDEN(2003, "无权限访问"),
    USER_NOT_FOUND(2004, "用户不存在"),
    TOKEN_INVALID(2005, "令牌无效"),
    USERNAME_EXISTS(2006, "用户名已存在"),
    PHONE_EXISTS(2007, "手机号已被注册"),
    ROLE_NOT_ALLOWED(2008, "该角色不支持自助注册"),

    // 跑团成员 3000-3999
    CLUB_NOT_FOUND(3001, "跑团不存在"),
    ALREADY_IN_CLUB(3002, "已是该跑团成员"),
    APPLY_STATUS_ERROR(3003, "申请状态不允许审核"),
    CAPTAIN_CONFLICT(3004, "团长唯一，转让冲突"),
    NOT_CLUB_MEMBER(3005, "非该跑团成员"),

    // 活动报名 4000-4999
    QUOTA_FULL(4001, "名额已满，可加入候补"),
    SIGNUP_CLOSED(4002, "报名已截止"),
    DUPLICATE_SIGNUP(4003, "重复报名"),
    DEADLINE_INVALID(4005, "报名截止时间晚于活动开始时间"),
    ACTIVITY_STATUS_INVALID(4006, "活动状态不允许该操作"),
    ACTIVITY_NOT_FOUND(4007, "活动不存在"),

    // 签到 5000-5999
    TOKEN_EXPIRED(5001, "签到令牌无效或已过期"),
    WINDOW_NOT_OPEN(5002, "签到窗口未开始"),
    WINDOW_CLOSED(5003, "签到窗口已结束"),
    NOT_SIGNED_UP(5004, "未报名，无法签到"),
    DUPLICATE_CHECKIN(5005, "已签到"),
    LOCATION_ABNORMAL(5007, "定位异常，待复核"),
    SUPPLEMENT_CONFLICT(5008, "已有有效签到，不能补签"),

    // 费用 6000-6999
    BILL_NOT_FOUND(6001, "账单不存在"),
    PAY_AMOUNT_MISMATCH(6002, "回调金额不一致"),
    REFUND_EXCEED(6003, "退款金额超过实收"),
    DUPLICATE_CALLBACK(6004, "重复回调"),
    FEE_ITEM_NOT_FOUND(6005, "收费项目不存在"),
    FEE_STANDARD_NOT_FOUND(6006, "收费标准不存在"),

    // 积分 7000-7999
    RULE_NOT_FOUND(7001, "积分规则不存在"),
    POINT_BALANCE_NEGATIVE(7002, "积分余额不足"),
    DUPLICATE_POINT(7003, "重复发放积分"),

    // 内容 8000-8999
    CONTENT_NOT_FOUND(8001, "相册或公告不存在"),
    FILE_TYPE_INVALID(8002, "文件类型非法"),
    CROSS_CLUB_DENIED(8003, "跨跑团访问被拒绝"),
    UPLOAD_LIMIT_EXCEED(8004, "超过上传数量或大小限制");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
