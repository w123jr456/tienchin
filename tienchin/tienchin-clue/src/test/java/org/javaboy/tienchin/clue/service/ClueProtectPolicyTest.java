package org.javaboy.tienchin.clue.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 线索保护期策略单元测试：覆盖默认值回落、基准线计算与超期判定。
 *
 * @author wangjingru
 */
class ClueProtectPolicyTest {

    @Test
    @DisplayName("未配置保护期时使用默认 7 天")
    void resolveProtectDaysWhenNull() {
        assertEquals(7, ClueProtectPolicy.resolveProtectDays(null));
    }

    @Test
    @DisplayName("保护期配置为 0 时回落到默认 7 天")
    void resolveProtectDaysWhenZero() {
        assertEquals(7, ClueProtectPolicy.resolveProtectDays(0));
    }

    @Test
    @DisplayName("保护期为负数时回落到默认 7 天")
    void resolveProtectDaysWhenNegative() {
        assertEquals(7, ClueProtectPolicy.resolveProtectDays(-3));
    }

    @Test
    @DisplayName("保护期为正数时按配置生效")
    void resolveProtectDaysWhenPositive() {
        assertEquals(15, ClueProtectPolicy.resolveProtectDays(15));
    }

    @Test
    @DisplayName("基准线为当前时间减去保护期天数")
    void deadlineSubtractsProtectDays() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 6, 10, 0);
        assertEquals(LocalDateTime.of(2026, 11, 29, 10, 0), ClueProtectPolicy.deadline(now, 7));
    }

    @Test
    @DisplayName("基准线计算传入非法保护期时同样按默认值处理")
    void deadlineFallsBackToDefaultDays() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 6, 10, 0);
        assertEquals(LocalDateTime.of(2026, 11, 29, 10, 0), ClueProtectPolicy.deadline(now, 0));
    }

    @Test
    @DisplayName("下次跟进时间早于基准线判定为超期")
    void expiredWhenNextTimeBeforeDeadline() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 6, 10, 0);
        assertTrue(ClueProtectPolicy.isExpired(now.minusDays(8), now, 7));
    }

    @Test
    @DisplayName("下次跟进时间晚于基准线不判定为超期")
    void notExpiredWhenNextTimeAfterDeadline() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 6, 10, 0);
        assertFalse(ClueProtectPolicy.isExpired(now.minusDays(3), now, 7));
    }

    @Test
    @DisplayName("恰好等于基准线不判定为超期")
    void notExpiredWhenExactlyOnDeadline() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 6, 10, 0);
        assertFalse(ClueProtectPolicy.isExpired(now.minusDays(7), now, 7));
    }

    @Test
    @DisplayName("没有下次跟进时间时不参与回收")
    void notExpiredWhenNextTimeIsNull() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 6, 10, 0);
        assertFalse(ClueProtectPolicy.isExpired(null, now, 7));
    }

    @Test
    @DisplayName("当前时间为空时抛出参数异常")
    void deadlineRejectsNullNow() {
        assertThrows(IllegalArgumentException.class, () -> ClueProtectPolicy.deadline(null, 7));
    }
}