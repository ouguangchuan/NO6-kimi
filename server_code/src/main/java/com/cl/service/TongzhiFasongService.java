package com.cl.service;

import com.cl.entity.TongzhijiluEntity;
import com.cl.entity.YishengyuyueEntity;

import java.util.Date;
import java.util.List;

/**
 * 通知发送服务接口
 */
public interface TongzhiFasongService {

    /**
     * 预约审核通过后，创建所有后续通知记录
     * @param yuyue 预约信息
     */
    void createAllNotifications(YishengyuyueEntity yuyue);

    /**
     * 发送单个通知
     * @param tongzhijiluId 通知记录ID
     * @return 是否发送成功
     */
    boolean sendNotification(Long tongzhijiluId);

    /**
     * 重试发送失败的通知
     * @param tongzhijiluId 通知记录ID
     * @return 是否发送成功
     */
    boolean retryNotification(Long tongzhijiluId);

    /**
     * 批量重试发送失败的通知
     * @param maxRetryCount 最大重试次数
     */
    void retryFailedNotifications(int maxRetryCount);

    /**
     * 获取待发送的通知列表
     * @return 待发送通知列表
     */
    List<TongzhijiluEntity> getPendingNotifications();

    /**
     * 获取发送失败的通知列表
     * @return 发送失败通知列表
     */
    List<TongzhijiluEntity> getFailedNotifications();

    /**
     * 定时任务：处理待发送的通知
     */
    void processPendingNotifications();

    /**
     * 生成通知内容
     * @param tongzhileixing 通知类型
     * @param yuyuebianhao 预约编号
     * @param jiuzhenshijian 就诊时间
     * @return 通知内容
     */
    String generateNotificationContent(Integer tongzhileixing, String yuyuebianhao, Date jiuzhenshijian);
}
