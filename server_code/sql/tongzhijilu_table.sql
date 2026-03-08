-- 通知记录表
-- 用于存储和管理就诊通知的发送记录、状态和重试信息

DROP TABLE IF EXISTS `tongzhijilu`;

CREATE TABLE `tongzhijilu` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `addtime` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `yuyuebianhao` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '预约编号',
  `zhanghao` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户账号',
  `shouji` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户手机',
  `yishengzhanghao` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '医生账号',
  `tongzhileixing` int(11) DEFAULT NULL COMMENT '通知类型（1-预约成功通知 2-就诊前一天提醒 3-就诊当天提醒 4-就诊前一小时提醒）',
  `tongzhineirong` text COLLATE utf8mb4_unicode_ci COMMENT '通知内容',
  `jihuafasongshijian` datetime DEFAULT NULL COMMENT '计划发送时间',
  `shijifasongshijian` datetime DEFAULT NULL COMMENT '实际发送时间',
  `fasongzhuangtai` int(11) DEFAULT '0' COMMENT '发送状态（0-待发送 1-发送成功 2-发送失败）',
  `shibaiyuanyin` text COLLATE utf8mb4_unicode_ci COMMENT '失败原因',
  `chongshicishu` int(11) DEFAULT '0' COMMENT '重试次数',
  `jiuzhenshijian` datetime DEFAULT NULL COMMENT '就诊时间',
  PRIMARY KEY (`id`),
  KEY `yuyuebianhao` (`yuyuebianhao`),
  KEY `zhanghao` (`zhanghao`),
  KEY `fasongzhuangtai` (`fasongzhuangtai`),
  KEY `tongzhileixing` (`tongzhileixing`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知记录';

-- 插入测试数据（可选）
-- INSERT INTO `tongzhijilu` VALUES 
-- (1, NOW(), 'YY20250327001', 'user001', '13800138000', 'doctor001', 1, '您的预约YY20250327001已成功，就诊时间为：2025-03-30 09:00', NOW(), NOW(), 1, NULL, 0, '2025-03-30 09:00:00'),
-- (2, NOW(), 'YY20250327001', 'user001', '13800138000', 'doctor001', 2, '提醒：您明天有就诊安排，预约编号：YY20250327001，就诊时间：2025-03-30 09:00', '2025-03-29 09:00:00', NULL, 0, NULL, 0, '2025-03-30 09:00:00');
