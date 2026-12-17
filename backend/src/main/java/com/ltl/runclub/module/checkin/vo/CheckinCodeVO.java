package com.ltl.runclub.module.checkin.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 生成签到码返回：令牌 + 过期时间
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckinCodeVO {
    private String token;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expireTime;
}
