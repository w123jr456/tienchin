package org.javaboy.tienchin.clue.task;

import org.javaboy.tienchin.clue.service.IClueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 线索公海回收定时任务
 * <p>
 * 在“系统监控 / 定时任务”中配置调用目标 {@code clueRecycleTask.recycle()} 即可，
 * 由 Quartz 的 JobInvokeUtil 按 beanName.method 反射调用，无需额外写 Job 类。
 *
 * @author tienchin
 */
@Component("clueRecycleTask")
public class ClueRecycleTask {

    private static final Logger log = LoggerFactory.getLogger(ClueRecycleTask.class);

    @Autowired
    private IClueService clueService;

    /**
     * 线索保护期（天），从 application.yml 的 tienchin.clue.protect-days 读取
     */
    @Value("${tienchin.clue.protect-days:7}")
    private Integer protectDays;

    /**
     * 回收超期未跟进的线索
     */
    public void recycle() {
        long begin = System.currentTimeMillis();
        int count = clueService.recycleExpiredClues(protectDays);
        if (log.isInfoEnabled()) {
            log.info("【线索公海回收】执行完成，保护期 {} 天，本次回收线索 {} 条，耗时 {} ms",
                    protectDays, count, System.currentTimeMillis() - begin);
        }
    }

    public Integer getProtectDays() {
        return protectDays;
    }
}
