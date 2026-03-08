package com.cl.task;

import com.cl.service.TongzhiFasongService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 通知定时任务
 */
@Component
public class TongzhiTask {

    private static final Logger logger = LoggerFactory.getLogger(TongzhiTask.class);

    @Autowired
    private TongzhiFasongService tongzhiFasongService;

    /**
     * 每分钟检查一次待发送的通知
     */
    @Scheduled(cron = "0 * * * * ?")
    public void processPendingNotifications() {
        logger.info("开始执行通知定时任务：处理待发送通知");
        try {
            tongzhiFasongService.processPendingNotifications();
        } catch (Exception e) {
            logger.error("处理待发送通知时发生错误：", e);
        }
    }

    /**
     * 每10分钟重试一次发送失败的通知
     */
    @Scheduled(cron = "0 */10 * * * ?")
    public void retryFailedNotifications() {
        logger.info("开始执行通知定时任务：重试发送失败的通知");
        try {
            tongzhiFasongService.retryFailedNotifications(3);
        } catch (Exception e) {
            logger.error("重试发送失败通知时发生错误：", e);
        }
    }
}
