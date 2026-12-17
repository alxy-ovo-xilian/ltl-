package com.ltl.runclub.module.stats.mapper;

import com.ltl.runclub.module.stats.vo.ActivityStatVO;
import com.ltl.runclub.module.stats.vo.ClubStatVO;
import com.ltl.runclub.module.stats.vo.MemberStatVO;
import com.ltl.runclub.module.stats.vo.SignupDetailVO;
import com.ltl.runclub.module.stats.vo.TrendPointVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

/**
 * 出勤统计聚合查询 Mapper（M5）
 *
 * 统计口径（必须严格一致）：
 *  - 签到率 = 有效签到人数 / 有效报名人数；分母不含已取消报名(0)和活动取消(4)的报名，也不含候补。
 *  - 成员出勤率 = 有效签到次数 / 已报名且活动已结束的活动次数。
 *  - 缺席 = 报名有效、活动已结束、但没有有效签到记录。
 *  - 补签计入有效签到。
 *
 * 有效签到 = checkin_record.status IN (1 正常, 2 迟到)；补签(source=2)写入 status=1，天然计入。
 * 有效报名 = activity_signup.status IN (1 已报名, 2 已签到, 3 缺席)，即排除 0(取消) 与 4(活动取消)。
 */
@Mapper
public interface StatsMapper {

    /**
     * 活动统计列表（实时聚合）。
     * 每个活动统计：有效报名数、有效签到数、迟到数、缺席数、签到率。
     * 缺席仅对「已结束(status=5)」的活动有意义，未结束活动缺席数为 0。
     */
    @Select("SELECT a.id AS activityId, a.title AS title, a.start_time AS startTime, a.status AS status, " +
            "  (SELECT COUNT(*) FROM activity_signup s " +
            "     WHERE s.activity_id = a.id AND s.deleted = 0 AND s.status IN (1,2,3)) AS signupCount, " +
            "  (SELECT COUNT(*) FROM checkin_record c " +
            "     WHERE c.activity_id = a.id AND c.deleted = 0 AND c.status IN (1,2)) AS checkinCount, " +
            "  (SELECT COUNT(*) FROM checkin_record c " +
            "     WHERE c.activity_id = a.id AND c.deleted = 0 AND c.status = 2) AS lateCount, " +
            "  (CASE WHEN a.status = 5 THEN " +
            "      (SELECT COUNT(*) FROM activity_signup s " +
            "         WHERE s.activity_id = a.id AND s.deleted = 0 AND s.status IN (1,2,3) " +
            "           AND NOT EXISTS (SELECT 1 FROM checkin_record c " +
            "                            WHERE c.activity_id = a.id AND c.user_id = s.user_id " +
            "                              AND c.deleted = 0 AND c.status IN (1,2))) " +
            "    ELSE 0 END) AS absentCount, " +
            "  (CASE WHEN (SELECT COUNT(*) FROM activity_signup s " +
            "                 WHERE s.activity_id = a.id AND s.deleted = 0 AND s.status IN (1,2,3)) = 0 " +
            "        THEN 0 " +
            "        ELSE ROUND((SELECT COUNT(*) FROM checkin_record c " +
            "                       WHERE c.activity_id = a.id AND c.deleted = 0 AND c.status IN (1,2)) * 100.0 " +
            "                  / (SELECT COUNT(*) FROM activity_signup s " +
            "                       WHERE s.activity_id = a.id AND s.deleted = 0 AND s.status IN (1,2,3)), 2) " +
            "   END) AS checkinRate " +
            "FROM activity a " +
            "WHERE a.club_id = #{clubId} AND a.deleted = 0 " +
            "ORDER BY a.start_time DESC, a.id DESC")
    List<ActivityStatVO> listActivityStat(@Param("clubId") Long clubId);

    /**
     * 成员统计列表（实时聚合）。
     * joinedCount = 已报名且活动已结束(status=5)的活动次数（按活动去重，同一活动只算一次）。
     * checkinCount = 该成员在该跑团已结束活动中的有效签到次数。
     * 出勤率 = checkinCount / joinedCount，分母为 0 时为 0。
     */
    @Select("SELECT m.user_id AS userId, u.nickname AS nickname, u.username AS username, u.avatar AS avatar, " +
            "       m.club_role AS clubRole, " +
            "  (SELECT COUNT(DISTINCT s.activity_id) FROM activity_signup s " +
            "     JOIN activity a ON a.id = s.activity_id " +
            "    WHERE s.user_id = m.user_id AND s.club_id = m.club_id AND s.deleted = 0 " +
            "      AND s.status IN (1,2,3) AND a.deleted = 0 AND a.status = 5) AS joinedCount, " +
            "  (SELECT COUNT(*) FROM checkin_record c " +
            "     JOIN activity a ON a.id = c.activity_id " +
            "    WHERE c.user_id = m.user_id AND a.club_id = m.club_id " +
            "      AND c.deleted = 0 AND c.status IN (1,2) AND a.deleted = 0 AND a.status = 5) AS checkinCount, " +
            "  (CASE WHEN (SELECT COUNT(DISTINCT s.activity_id) FROM activity_signup s " +
            "                 JOIN activity a ON a.id = s.activity_id " +
            "                WHERE s.user_id = m.user_id AND s.club_id = m.club_id AND s.deleted = 0 " +
            "                  AND s.status IN (1,2,3) AND a.deleted = 0 AND a.status = 5) = 0 " +
            "        THEN 0 " +
            "        ELSE ROUND((SELECT COUNT(*) FROM checkin_record c " +
            "                       JOIN activity a ON a.id = c.activity_id " +
            "                      WHERE c.user_id = m.user_id AND a.club_id = m.club_id " +
            "                        AND c.deleted = 0 AND c.status IN (1,2) " +
            "                        AND a.deleted = 0 AND a.status = 5) * 100.0 " +
            "                  / (SELECT COUNT(DISTINCT s.activity_id) FROM activity_signup s " +
            "                       JOIN activity a ON a.id = s.activity_id " +
            "                      WHERE s.user_id = m.user_id AND s.club_id = m.club_id AND s.deleted = 0 " +
            "                        AND s.status IN (1,2,3) AND a.deleted = 0 AND a.status = 5), 2) " +
            "   END) AS attendanceRate, " +
            "  (SELECT MAX(c.checkin_time) FROM checkin_record c " +
            "     JOIN activity a ON a.id = c.activity_id " +
            "    WHERE c.user_id = m.user_id AND a.club_id = m.club_id " +
            "      AND c.deleted = 0 AND c.status IN (1,2) AND a.deleted = 0) AS lastCheckinTime " +
            "FROM club_member m " +
            "LEFT JOIN sys_user u ON u.id = m.user_id AND u.deleted = 0 " +
            "WHERE m.club_id = #{clubId} AND m.deleted = 0 AND m.status = 1 " +
            "ORDER BY m.club_role ASC, m.join_time ASC, m.id ASC")
    List<MemberStatVO> listMemberStat(@Param("clubId") Long clubId);

    /**
     * 活动明细下钻：该活动报名名单 + 签到状态逐条（数字与名单对齐）。
     * 返回该活动全部有效报名，LEFT JOIN 签到记录（一人至多一条有效签到）。
     */
    @Select("SELECT s.id AS signupId, s.user_id AS userId, u.nickname AS nickname, " +
            "       u.username AS username, s.group_name AS groupName, s.status AS signupStatus, " +
            "       c.status AS checkinStatus, c.checkin_time AS checkinTime, c.source AS checkinSource " +
            "FROM activity_signup s " +
            "LEFT JOIN sys_user u ON u.id = s.user_id AND u.deleted = 0 " +
            "LEFT JOIN checkin_record c ON c.activity_id = s.activity_id AND c.user_id = s.user_id AND c.deleted = 0 " +
            "WHERE s.activity_id = #{activityId} AND s.deleted = 0 " +
            "  AND s.status IN (1,2,3) " +
            "ORDER BY s.id ASC")
    List<SignupDetailVO> listSignupDetail(@Param("activityId") Long activityId);

    /**
     * 跑团统计：活动总数、平均签到率（各活动签到率求平均）、活跃成员数。
     */
    @Select("SELECT " +
            "  (SELECT COUNT(*) FROM activity a WHERE a.club_id = #{clubId} AND a.deleted = 0) AS activityCount, " +
            "  (SELECT COALESCE(ROUND(AVG(r.rate), 2), 0) FROM " +
            "     (SELECT CASE WHEN (SELECT COUNT(*) FROM activity_signup s " +
            "                          WHERE s.activity_id = a.id AND s.deleted = 0 AND s.status IN (1,2,3)) = 0 " +
            "                  THEN 0 " +
            "                  ELSE (SELECT COUNT(*) FROM checkin_record c " +
            "                          WHERE c.activity_id = a.id AND c.deleted = 0 AND c.status IN (1,2)) * 100.0 " +
            "                       / (SELECT COUNT(*) FROM activity_signup s " +
            "                            WHERE s.activity_id = a.id AND s.deleted = 0 AND s.status IN (1,2,3)) " +
            "             END AS rate " +
            "        FROM activity a WHERE a.club_id = #{clubId} AND a.deleted = 0) r) AS avgCheckinRate, " +
            "  (SELECT COUNT(*) FROM club_member m WHERE m.club_id = #{clubId} AND m.deleted = 0 AND m.status = 1) AS activeMemberCount, " +
            "  (SELECT COALESCE(SUM(b.amount), 0) FROM fee_bill b WHERE b.club_id = #{clubId} AND b.deleted = 0) AS feeReceivable, " +
            "  (SELECT COALESCE(SUM(b.paid_amount), 0) FROM fee_bill b WHERE b.club_id = #{clubId} AND b.deleted = 0) AS feePaid")
    ClubStatVO getClubStat(@Param("clubId") Long clubId);

    /**
     * 平台整体签到率 = 有效签到总数 / 有效报名总数（全局，含所有跑团）。
     */
    @Select("SELECT CASE " +
            "  WHEN (SELECT COUNT(*) FROM activity_signup s WHERE s.deleted = 0 AND s.status IN (1,2,3)) = 0 THEN 0 " +
            "  ELSE ROUND((SELECT COUNT(*) FROM checkin_record c WHERE c.deleted = 0 AND c.status IN (1,2)) * 100.0 " +
            "              / (SELECT COUNT(*) FROM activity_signup s WHERE s.deleted = 0 AND s.status IN (1,2,3)), 2) " +
            "END")
    BigDecimal totalCheckinRate();

    /**
     * 近 7 天趋势：按天统计新增活动数与新增签到数。
     */
    @Select("SELECT d.d AS date, " +
            "  COALESCE((SELECT COUNT(*) FROM activity a WHERE a.deleted = 0 AND DATE(a.create_time) = d.d), 0) AS activityCount, " +
            "  COALESCE((SELECT COUNT(*) FROM checkin_record c WHERE c.deleted = 0 AND DATE(c.create_time) = d.d), 0) AS checkinCount " +
            "FROM ( " +
            "  SELECT DATE_SUB(CURDATE(), INTERVAL 6 DAY) AS d UNION ALL " +
            "  SELECT DATE_SUB(CURDATE(), INTERVAL 5 DAY) UNION ALL " +
            "  SELECT DATE_SUB(CURDATE(), INTERVAL 4 DAY) UNION ALL " +
            "  SELECT DATE_SUB(CURDATE(), INTERVAL 3 DAY) UNION ALL " +
            "  SELECT DATE_SUB(CURDATE(), INTERVAL 2 DAY) UNION ALL " +
            "  SELECT DATE_SUB(CURDATE(), INTERVAL 1 DAY) UNION ALL " +
            "  SELECT CURDATE() " +
            ") d ORDER BY d.d ASC")
    List<TrendPointVO> trendLast7Days();
}
