package org.javaboy.tienchin.clue.service;

import java.time.LocalDateTime;

/**
 * 线索保护期策略。
 * <p>
 * 把“保护期取值”和“是否超期”的判定从服务实现中抽出来，形成无副作用的纯函数，
 * 便于单元测试覆盖，也方便后续调整规则时只改一处。
 *
 * @author wangjingru
 */
public final class ClueProtectPolicy {

    /**
     * 未配置保护期时使用的默认天数。
     */
    public static final int DEFAULT_PROTECT_DAYS = 7;

    private ClueProtectPolicy() {
    }

    /**
     * 解析保护期天数：未配置、零或负数一律回落到默认值。
     *
     * @param protectDays 配置的保护期天数，允许为空
     * @return 实际生效的保护期天数
     */
    public static int resolveProtectDays(Integer protectDays) {
        if (protectDays == null || protectDays <= 0) {
            return DEFAULT_PROTECT_DAYS;
        }
        return protectDays;
    }

    /**
     * 计算超期判定基准线：下次跟进时间早于该基准线即视为超期。
     *
     * @param now         当前时间
     * @param protectDays 保护期天数
     * @return 基准时间
     */
    public static LocalDateTime deadline(LocalDateTime now, int protectDays) {
        if (now == null) {
            throw new IllegalArgumentException("当前时间不能为空");
        }
        return now.minusDays(resolveProtectDays(protectDays));
    }

    /**
     * 判断某条线索是否已超出保护期。
     *
     * @param nextTime    下次跟进时间，为空表示没有跟进计划，不参与回收
     * @param now         当前时间
     * @param protectDays 保护期天数
     * @return 已超期返回 true
     */
    public static boolean isExpired(LocalDateTime nextTime, LocalDateTime now, int protectDays) {
        if (nextTime == null) {
            return false;
        }
        return nextTime.isBefore(deadline(now, protectDays));
    }
}