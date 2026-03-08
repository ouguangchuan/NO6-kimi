package com.cl.service.impl;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.cl.entity.*;
import com.cl.service.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 通知发送服务实现类
 */
@Service("tongzhiFasongService")
public class TongzhiFasongServiceImpl implements TongzhiFasongService {

    private static final Logger logger = LoggerFactory.getLogger(TongzhiFasongServiceImpl.class);

    @Autowired
    private TongzhijiluService tongzhijiluService;

    @Autowired
    private JiuzhentongzhiService jiuzhentongzhiService;

    @Autowired
    private ChatMessageService chatMessageService;

    @Autowired
    private YonghuService yonghuService;

    @Autowired
    private YishengService yishengService;

    // 最大重试次数
    private static final int MAX_RETRY_COUNT = 3;

    // 通知类型常量
    private static final int TONGZHI_YUYUE_CHENGGONG = 1;      // 预约成功通知
    private static final int TONGZHI_JIUZHEN_QIAN_YITIAN = 2;  // 就诊前一天提醒
    private static final int TONGZHI_JIUZHEN_DANGTIAN = 3;     // 就诊当天提醒
    private static final int TONGZHI_JIUZHEN_QIAN_YIXIAOSHI = 4; // 就诊前一小时提醒

    // 发送状态常量
    private static final int FASONG_DAIFASONG = 0;   // 待发送
    private static final int FASONG_CHENGGONG = 1;   // 发送成功
    private static final int FASONG_SHIBAI = 2;      // 发送失败

    @Override
    @Transactional
    public void createAllNotifications(YishengyuyueEntity yuyue) {
        if (yuyue == null || yuyue.getYuyueshijian() == null) {
            logger.error("预约信息为空或预约时间为空，无法创建通知");
            return;
        }

        Date yuyueTime = yuyue.getYuyueshijian();
        Date now = new Date();

        // 1. 创建预约成功通知（立即发送）
        createNotificationRecord(yuyue, TONGZHI_YUYUE_CHENGGONG, now, 
            "您的预约" + yuyue.getYuyuebianhao() + "已成功，就诊时间为：" + formatDate(yuyueTime));

        // 2. 创建就诊前一天提醒
        Date oneDayBefore = getDaysBefore(yuyueTime, 1);
        if (oneDayBefore.after(now)) {
            createNotificationRecord(yuyue, TONGZHI_JIUZHEN_QIAN_YITIAN, oneDayBefore,
                "提醒：您明天有就诊安排，预约编号：" + yuyue.getYuyuebianhao() + "，就诊时间：" + formatDate(yuyueTime));
        }

        // 3. 创建就诊当天提醒
        Date sameDayMorning = getSameDayMorning(yuyueTime);
        if (sameDayMorning.after(now)) {
            createNotificationRecord(yuyue, TONGZHI_JIUZHEN_DANGTIAN, sameDayMorning,
                "提醒：您今天有就诊安排，预约编号：" + yuyue.getYuyuebianhao() + "，就诊时间：" + formatDate(yuyueTime));
        }

        // 4. 创建就诊前一小时提醒
        Date oneHourBefore = getHoursBefore(yuyueTime, 1);
        if (oneHourBefore.after(now)) {
            createNotificationRecord(yuyue, TONGZHI_JIUZHEN_QIAN_YIXIAOSHI, oneHourBefore,
                "提醒：您的就诊将在1小时后开始，预约编号：" + yuyue.getYuyuebianhao() + "，请提前准备。");
        }

        logger.info("已为预约 {} 创建所有通知记录", yuyue.getYuyuebianhao());

        // 立即发送预约成功通知
        sendImmediateNotification(yuyue, TONGZHI_YUYUE_CHENGGONG);
    }

    /**
     * 创建通知记录
     */
    private void createNotificationRecord(YishengyuyueEntity yuyue, int tongzhileixing, 
                                          Date jihuafasongshijian, String content) {
        TongzhijiluEntity tongzhijilu = new TongzhijiluEntity();
        tongzhijilu.setYuyuebianhao(yuyue.getYuyuebianhao());
        tongzhijilu.setZhanghao(yuyue.getZhanghao());
        tongzhijilu.setShouji(yuyue.getShouji());
        tongzhijilu.setYishengzhanghao(yuyue.getYishengzhanghao());
        tongzhijilu.setTongzhileixing(tongzhileixing);
        tongzhijilu.setTongzhineirong(content);
        tongzhijilu.setJihuafasongshijian(jihuafasongshijian);
        tongzhijilu.setFasongzhuangtai(FASONG_DAIFASONG);
        tongzhijilu.setChongshicishu(0);
        tongzhijilu.setJiuzhenshijian(yuyue.getYuyueshijian());
        tongzhijilu.setAddtime(new Date());

        tongzhijiluService.insert(tongzhijilu);
        logger.info("创建通知记录：类型={}, 预约编号={}, 计划发送时间={}", 
            tongzhileixing, yuyue.getYuyuebianhao(), jihuafasongshijian);
    }

    /**
     * 立即发送预约成功通知（同时创建就诊通知记录）
     */
    private void sendImmediateNotification(YishengyuyueEntity yuyue, int tongzhileixing) {
        try {
            // 1. 查找待发送的预约成功通知
            EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<>();
            ew.eq("yuyuebianhao", yuyue.getYuyuebianhao());
            ew.eq("tongzhileixing", tongzhileixing);
            ew.eq("fasongzhuangtai", FASONG_DAIFASONG);
            
            List<TongzhijiluEntity> list = tongzhijiluService.selectList(ew);
            
            for (TongzhijiluEntity tongzhijilu : list) {
                boolean success = doSendNotification(tongzhijilu);
                
                if (success) {
                    // 同时创建就诊通知记录（用于前端展示）
                    createJiuzhenTongzhi(yuyue);
                }
            }
        } catch (Exception e) {
            logger.error("立即发送预约成功通知失败：", e);
        }
    }

    /**
     * 创建就诊通知记录（用于前端展示）
     */
    private void createJiuzhenTongzhi(YishengyuyueEntity yuyue) {
        try {
            JiuzhentongzhiEntity jiuzhentongzhi = new JiuzhentongzhiEntity();
            jiuzhentongzhi.setTongzhibianhao("TZ" + System.currentTimeMillis());
            jiuzhentongzhi.setYishengzhanghao(yuyue.getYishengzhanghao());
            jiuzhentongzhi.setDianhua(yuyue.getDianhua());
            jiuzhentongzhi.setJiuzhenshijian(yuyue.getYuyueshijian());
            jiuzhentongzhi.setTongzhishijian(new Date());
            jiuzhentongzhi.setZhanghao(yuyue.getZhanghao());
            jiuzhentongzhi.setShouji(yuyue.getShouji());
            jiuzhentongzhi.setTongzhibeizhu("您的预约" + yuyue.getYuyuebianhao() + "已确认，请按时就诊");
            jiuzhentongzhi.setAddtime(new Date());
            
            jiuzhentongzhiService.insert(jiuzhentongzhi);
            logger.info("创建就诊通知记录成功：预约编号={}", yuyue.getYuyuebianhao());
        } catch (Exception e) {
            logger.error("创建就诊通知记录失败：", e);
        }
    }

    @Override
    public boolean sendNotification(Long tongzhijiluId) {
        TongzhijiluEntity tongzhijilu = tongzhijiluService.selectById(tongzhijiluId);
        if (tongzhijilu == null) {
            logger.error("通知记录不存在：ID={}", tongzhijiluId);
            return false;
        }
        return doSendNotification(tongzhijilu);
    }

    /**
     * 执行实际的通知发送
     */
    private boolean doSendNotification(TongzhijiluEntity tongzhijilu) {
        try {
            logger.info("开始发送通知：ID={}, 类型={}, 接收人={}", 
                tongzhijilu.getId(), tongzhijilu.getTongzhileixing(), tongzhijilu.getShouji());

            // 模拟发送通知（实际项目中这里可以集成短信、推送等）
            boolean success = simulateSendNotification(tongzhijilu);

            if (success) {
                // 发送成功
                tongzhijilu.setFasongzhuangtai(FASONG_CHENGGONG);
                tongzhijilu.setShijifasongshijian(new Date());
                tongzhijilu.setShibaiyuanyin(null);
                logger.info("通知发送成功：ID={}", tongzhijilu.getId());
            } else {
                // 发送失败
                tongzhijilu.setFasongzhuangtai(FASONG_SHIBAI);
                tongzhijilu.setShibaiyuanyin("模拟发送失败");
                tongzhijilu.setChongshicishu(tongzhijilu.getChongshicishu() + 1);
                logger.error("通知发送失败：ID={}", tongzhijilu.getId());
            }

            tongzhijiluService.updateById(tongzhijilu);
            return success;

        } catch (Exception e) {
            logger.error("发送通知时发生异常：ID=" + tongzhijilu.getId(), e);
            
            // 记录失败状态
            tongzhijilu.setFasongzhuangtai(FASONG_SHIBAI);
            tongzhijilu.setShibaiyuanyin(e.getMessage());
            tongzhijilu.setChongshicishu(tongzhijilu.getChongshicishu() + 1);
            tongzhijiluService.updateById(tongzhijilu);
            
            return false;
        }
    }

    /**
     * 发送通知给用户
     * 通过系统消息的方式发送给用户
     */
    private boolean simulateSendNotification(TongzhijiluEntity tongzhijilu) {
        try {
            // 1. 获取用户信息
            String zhanghao = tongzhijilu.getZhanghao();
            String yishengzhanghao = tongzhijilu.getYishengzhanghao();
            
            if (zhanghao == null || yishengzhanghao == null) {
                logger.error("用户账号或医生账号为空，无法发送通知");
                return false;
            }
            
            // 2. 查询用户ID
            EntityWrapper<YonghuEntity> userWrapper = new EntityWrapper<>();
            userWrapper.eq("zhanghao", zhanghao);
            YonghuEntity user = yonghuService.selectOne(userWrapper);
            
            if (user == null) {
                logger.error("未找到用户：zhanghao={}", zhanghao);
                return false;
            }
            
            // 3. 查询医生ID
            EntityWrapper<YishengEntity> doctorWrapper = new EntityWrapper<>();
            doctorWrapper.eq("yishengzhanghao", yishengzhanghao);
            YishengEntity doctor = yishengService.selectOne(doctorWrapper);
            
            if (doctor == null) {
                logger.error("未找到医生：yishengzhanghao={}", yishengzhanghao);
                return false;
            }
            
            // 4. 创建系统消息
            ChatMessageEntity chatMessage = new ChatMessageEntity();
            chatMessage.setUid(doctor.getId());  // 发送者ID（医生）
            chatMessage.setFid(user.getId());     // 接收者ID（用户）
            chatMessage.setContent(tongzhijilu.getTongzhineirong());
            chatMessage.setFormat(1);  // 1:文字
            chatMessage.setIsRead(0);  // 0:未读
            chatMessage.setAddtime(new Date());
            
            // 5. 保存消息到数据库
            boolean success = chatMessageService.insert(chatMessage);
            
            if (success) {
                logger.info("通知发送成功：通知ID={}, 用户={}, 内容={}", 
                    tongzhijilu.getId(), zhanghao, tongzhijilu.getTongzhineirong());
            } else {
                logger.error("通知发送失败：通知ID={}, 用户={}", tongzhijilu.getId(), zhanghao);
            }
            
            return success;
            
        } catch (Exception e) {
            logger.error("发送通知时发生异常：通知ID=" + tongzhijilu.getId(), e);
            return false;
        }
    }

    @Override
    public boolean retryNotification(Long tongzhijiluId) {
        TongzhijiluEntity tongzhijilu = tongzhijiluService.selectById(tongzhijiluId);
        if (tongzhijilu == null) {
            logger.error("通知记录不存在：ID={}", tongzhijiluId);
            return false;
        }

        if (tongzhijilu.getChongshicishu() >= MAX_RETRY_COUNT) {
            logger.warn("通知已达到最大重试次数：ID={}", tongzhijiluId);
            return false;
        }

        // 重置状态为待发送
        tongzhijilu.setFasongzhuangtai(FASONG_DAIFASONG);
        tongzhijiluService.updateById(tongzhijilu);

        // 重新发送
        return sendNotification(tongzhijiluId);
    }

    @Override
    public void retryFailedNotifications(int maxRetryCount) {
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<>();
        ew.eq("fasongzhuangtai", FASONG_SHIBAI);
        ew.lt("chongshicishu", maxRetryCount);
        
        List<TongzhijiluEntity> failedList = tongzhijiluService.selectList(ew);
        
        logger.info("开始批量重试发送失败的通知，共 {} 条", failedList.size());
        
        for (TongzhijiluEntity tongzhijilu : failedList) {
            retryNotification(tongzhijilu.getId());
        }
    }

    @Override
    public List<TongzhijiluEntity> getPendingNotifications() {
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<>();
        ew.eq("fasongzhuangtai", FASONG_DAIFASONG);
        ew.le("jihuafasongshijian", new Date()); // 计划发送时间已到
        return tongzhijiluService.selectList(ew);
    }

    @Override
    public List<TongzhijiluEntity> getFailedNotifications() {
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<>();
        ew.eq("fasongzhuangtai", FASONG_SHIBAI);
        return tongzhijiluService.selectList(ew);
    }

    @Override
    public void processPendingNotifications() {
        List<TongzhijiluEntity> pendingList = getPendingNotifications();
        
        logger.info("处理待发送通知，共 {} 条", pendingList.size());
        
        for (TongzhijiluEntity tongzhijilu : pendingList) {
            sendNotification(tongzhijilu.getId());
        }
    }

    @Override
    public String generateNotificationContent(Integer tongzhileixing, String yuyuebianhao, Date jiuzhenshijian) {
        String dateStr = formatDate(jiuzhenshijian);
        
        switch (tongzhileixing) {
            case TONGZHI_YUYUE_CHENGGONG:
                return "您的预约" + yuyuebianhao + "已成功，就诊时间为：" + dateStr;
            case TONGZHI_JIUZHEN_QIAN_YITIAN:
                return "提醒：您明天有就诊安排，预约编号：" + yuyuebianhao + "，就诊时间：" + dateStr;
            case TONGZHI_JIUZHEN_DANGTIAN:
                return "提醒：您今天有就诊安排，预约编号：" + yuyuebianhao + "，就诊时间：" + dateStr;
            case TONGZHI_JIUZHEN_QIAN_YIXIAOSHI:
                return "提醒：您的就诊将在1小时后开始，预约编号：" + yuyuebianhao + "，请提前准备。";
            default:
                return "就诊提醒：预约编号" + yuyuebianhao;
        }
    }

    // 工具方法
    private String formatDate(Date date) {
        if (date == null) return "";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        return sdf.format(date);
    }

    private Date getDaysBefore(Date date, int days) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.DAY_OF_YEAR, -days);
        return cal.getTime();
    }

    private Date getHoursBefore(Date date, int hours) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.HOUR_OF_DAY, -hours);
        return cal.getTime();
    }

    private Date getSameDayMorning(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 8);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        return cal.getTime();
    }
}
