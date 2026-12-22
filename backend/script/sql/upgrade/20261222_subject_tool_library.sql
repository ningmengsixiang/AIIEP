-- 2026-12-22 训练科目库 / 训练工具库 / 关卡库扩展
-- 适用于已运行库：新增表、母版种子、演示租户种子，并扩展关卡为 5 类训练工具 14 个关卡。

CREATE TABLE IF NOT EXISTS `focus_subject` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` varchar(20) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '000000' COMMENT '租户编号',
  `subject_code` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '科目编码',
  `subject_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '科目名称',
  `category` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '能力分类（注意/记忆/感知/执行/社交/放松）',
  `dimension_codes` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '关联训练维度（逗号分隔）',
  `age_range` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '适用年龄',
  `description` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '科目说明',
  `status` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '1' COMMENT '状态（1启用 0停用）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `del_flag` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '删除标志',
  `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_subject_code` (`tenant_id`,`subject_code`)
) ENGINE=InnoDB AUTO_INCREMENT=20700 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='训练科目库';

CREATE TABLE IF NOT EXISTS `focus_train_tool` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` varchar(20) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '000000' COMMENT '租户编号',
  `tool_code` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '工具编码（与关卡 game_type 对应）',
  `tool_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '工具名称',
  `subject_code` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '所属科目编码',
  `play_guide` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '玩法说明',
  `train_hint` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '训练目标提示',
  `status` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '1' COMMENT '状态（1启用 0停用）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `del_flag` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '删除标志',
  `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tool_code` (`tenant_id`,`tool_code`)
) ENGINE=InnoDB AUTO_INCREMENT=20700 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='训练工具库';

-- 母版科目（000000）
INSERT INTO `focus_subject` (`id`,`tenant_id`,`subject_code`,`subject_name`,`category`,`dimension_codes`,`age_range`,`description`,`status`,`sort_order`,`del_flag`,`create_time`) VALUES
(20501,'000000','ATT-FIND','视觉搜寻','注意','P-EY,S-SP','4-9','在较多干扰图案中快速找到目标，训练视觉注意与空间扫描。','1',1,'0',NOW()),
(20502,'000000','ATT-SCHULTE','注意稳定性','注意','P-EY,S-SP','4-10','按照数字顺序持续寻找目标，训练注意稳定性与手眼协调。','1',2,'0',NOW()),
(20503,'000000','MEM-GRID','工作记忆','记忆','P-EM,S-SP','4-10','观察并记住目标卡片的位置，再逐一复现，训练短时工作记忆。','1',3,'0',NOW()),
(20504,'000000','SENSORY-SOUND','听觉辨别','感知','P-EY,P-SI','4-9','听辨常见物品的语音名称并找到对应图片，训练听觉辨别与词图匹配。','1',4,'0',NOW()),
(20505,'000000','REACT-RHYTHM','反应抑制','执行','S-SC,P-EM','4-9','根据红绿灯信号做出点击或等待反应，训练抑制控制与规则理解。','1',5,'0',NOW()),
(20506,'000000','BODY-BALANCE','身体平衡','感知','S-SC,S-PR','4-10','通过重心转移与姿势控制训练身体平衡和本体觉。','1',6,'0',NOW()),
(20507,'000000','TACTILE-TOUCH','触觉辨识','感知','S-TC','4-9','通过触摸不同材质与形状进行辨别，降低触觉敏感并提升辨识力。','1',7,'0',NOW()),
(20508,'000000','SOCIAL-PLAY','情景社交','社交','P-SI,P-TN','4-10','在情景游戏中练习轮流、等待与互动回应，提升社交沟通能力。','1',8,'0',NOW())
ON DUPLICATE KEY UPDATE `subject_name`=VALUES(`subject_name`),`category`=VALUES(`category`),`dimension_codes`=VALUES(`dimension_codes`),`age_range`=VALUES(`age_range`),`description`=VALUES(`description`),`status`=VALUES(`status`),`sort_order`=VALUES(`sort_order`);

-- 母版工具（000000）
INSERT INTO `focus_train_tool` (`id`,`tenant_id`,`tool_code`,`tool_name`,`subject_code`,`play_guide`,`train_hint`,`status`,`sort_order`,`del_flag`,`create_time`) VALUES
(20601,'000000','find_symbol','找一找·目标搜寻','ATT-FIND','观察示例目标图案，在一组卡片中找出相同图案并点击；难度越高干扰卡片越多。','先让儿童看清目标，再开始寻找；点击错误时温和提示，不催促。','1',1,'0',NOW()),
(20602,'000000','memory_grid','记忆方格','MEM-GRID','九宫格中会先亮起若干目标卡片，记住它们的位置，再逐一找出刚才亮起的卡片。','引导儿童先看完整轮展示再动手，可轻声复述位置帮助记忆。','1',2,'0',NOW()),
(20603,'000000','schulte_grid','舒尔特方格','ATT-SCHULTE','按 1、2、3……的顺序依次点击数字方格；L1 为 2×2，L2/L3 为 3×3。','提醒儿童按顺序找数字，可先指出下一个数字的位置。','1',3,'0',NOW()),
(20604,'000000','sound_match','听音辨图','SENSORY-SOUND','听语音说出的物品名称，在图片卡片中找出对应物品并点击。','可重复播放语音；必要时展示文字提示，确认儿童听清后再选择。','1',4,'0',NOW()),
(20605,'000000','go_nogo','节奏红绿灯','REACT-RHYTHM','屏幕会随机亮起绿灯或红灯；绿灯亮时点击按钮，红灯亮时停一停不点击。','强调红灯时手放好不点击；儿童等待成功也要及时表扬。','1',5,'0',NOW())
ON DUPLICATE KEY UPDATE `tool_name`=VALUES(`tool_name`),`subject_code`=VALUES(`subject_code`),`play_guide`=VALUES(`play_guide`),`train_hint`=VALUES(`train_hint`),`status`=VALUES(`status`),`sort_order`=VALUES(`sort_order`);

-- 其余租户复制母版科目 / 工具
INSERT INTO `focus_subject` (`tenant_id`,`subject_code`,`subject_name`,`category`,`dimension_codes`,`age_range`,`description`,`status`,`sort_order`,`del_flag`,`create_time`)
SELECT t.tenant_id, m.subject_code, m.subject_name, m.category, m.dimension_codes, m.age_range, m.description, m.status, m.sort_order, '0', NOW()
FROM sys_tenant t JOIN focus_subject m ON m.tenant_id='000000' AND m.del_flag='0'
WHERE t.tenant_id <> '000000'
  AND NOT EXISTS (SELECT 1 FROM focus_subject x WHERE x.tenant_id=t.tenant_id AND x.subject_code=m.subject_code);

INSERT INTO `focus_train_tool` (`tenant_id`,`tool_code`,`tool_name`,`subject_code`,`play_guide`,`train_hint`,`status`,`sort_order`,`del_flag`,`create_time`)
SELECT t.tenant_id, m.tool_code, m.tool_name, m.subject_code, m.play_guide, m.train_hint, m.status, m.sort_order, '0', NOW()
FROM sys_tenant t JOIN focus_train_tool m ON m.tenant_id='000000' AND m.del_flag='0'
WHERE t.tenant_id <> '000000'
  AND NOT EXISTS (SELECT 1 FROM focus_train_tool x WHERE x.tenant_id=t.tenant_id AND x.tool_code=m.tool_code);

-- 母版关卡库扩展为 14 个关卡，覆盖 5 类训练工具
UPDATE focus_level SET level_name='找一找·森林伙伴', dimensions='P-EY,S-SP', difficulty='1', game_type='find_symbol', duration_sec=180, age_range='4-8', sort_order=1,
  play_desc='森林伙伴卡片中藏着一个和示例相同的图案，仔细找一找，找到就轻轻点一下它。', asset_version='v2' WHERE tenant_id='000000' AND level_code='LV-01';
UPDATE focus_level SET level_name='找一找·海洋寻宝', dimensions='P-EY,S-SP', difficulty='2', game_type='find_symbol', duration_sec=210, age_range='4-9', sort_order=2,
  play_desc='海洋里藏着许多宝贝，看清目标图案，在一组卡片里把它找出来。', asset_version='v2' WHERE tenant_id='000000' AND level_code='LV-02';
UPDATE focus_level SET level_name='找一找·星空密码', dimensions='S-SP,P-EM', difficulty='3', game_type='find_symbol', duration_sec=240, age_range='5-10', sort_order=3,
  play_desc='星星卡片变多了，看清目标图案，耐心地把它从星空中找出来。', asset_version='v2' WHERE tenant_id='000000' AND level_code='LV-03';
UPDATE focus_level SET level_name='记忆方格·水果篮', dimensions='P-EM,S-SP', difficulty='1', game_type='memory_grid', duration_sec=180, age_range='4-8', sort_order=4,
  play_desc='先记住哪些水果卡片亮起来，等它们藏好后，再一张一张点出来。', asset_version='v2' WHERE tenant_id='000000' AND level_code='LV-04';
INSERT INTO focus_level (`id`,`tenant_id`,`level_code`,`level_name`,`dimensions`,`difficulty`,`play_desc`,`duration_sec`,`age_range`,`asset_version`,`game_type`,`status`,`sort_order`,`remark`,`del_flag`,`create_time`) VALUES
(20305,'000000','LV-05','记忆方格·动物回家','P-EM,S-SP','2','小动物们亮起来啦，记住它们的位置，等藏好后帮它们一张张回家。',210,'4-9','v2','memory_grid','1',5,'','0',NOW()),
(20306,'000000','LV-06','记忆方格·彩虹挑战','P-EM,S-SP','3','彩虹卡片亮起更多啦，仔细记住每一张的位置，再按顺序找出来。',240,'5-10','v2','memory_grid','1',6,'','0',NOW()),
(20307,'000000','LV-07','舒尔特方格·数字小火车','S-SP,P-EY','1','从数字 1 开始，按顺序轻轻点数字，把数字小火车慢慢开起来。',180,'4-8','v2','schulte_grid','1',7,'','0',NOW()),
(20308,'000000','LV-08','舒尔特方格·彩色星球','S-SP,P-EY','2','数字藏在彩色星球方格中，按 1 到 9 的顺序把它们一一点亮。',210,'4-9','v2','schulte_grid','1',8,'','0',NOW()),
(20309,'000000','LV-09','舒尔特方格·数字冲刺','S-SP,P-EY','3','方格里的数字更多了，保持专注，按顺序又快又准地点完它们。',240,'5-10','v2','schulte_grid','1',9,'','0',NOW()),
(20310,'000000','LV-10','听音辨图·农场音乐会','P-EY,S-CO','1','听一听语音说的是什么，在农场图片卡片中找出对应的物品并点击。',180,'4-8','v2','sound_match','1',10,'','0',NOW()),
(20311,'000000','LV-11','听音辨图·乐器小乐队','P-EY,P-SI','2','小乐队开始演奏啦，听清物品名称，再找出对应的图片卡片。',210,'4-9','v2','sound_match','1',11,'','0',NOW()),
(20312,'000000','LV-12','听音辨图·森林音乐会','P-EY,P-SI','3','森林音乐会里声音更多了，仔细听清楚再选择对应的图片。',240,'5-10','v2','sound_match','1',12,'','0',NOW()),
(20313,'000000','LV-13','节奏红绿灯·稳稳出发','S-SC,P-EM','1','看到绿灯亮起就轻轻点一下，看到红灯亮起就停一停，手放好先不点。',180,'4-8','v2','go_nogo','1',13,'','0',NOW()),
(20314,'000000','LV-14','节奏红绿灯·森林小路','S-SC,P-EM','2','走过森林小路，绿灯亮时点一下前进，红灯亮时停下来等一等。',210,'4-9','v2','go_nogo','1',14,'','0',NOW())
ON DUPLICATE KEY UPDATE `level_name`=VALUES(`level_name`),`dimensions`=VALUES(`dimensions`),`difficulty`=VALUES(`difficulty`),`play_desc`=VALUES(`play_desc`),`duration_sec`=VALUES(`duration_sec`),`age_range`=VALUES(`age_range`),`asset_version`=VALUES(`asset_version`),`game_type`=VALUES(`game_type`),`status`=VALUES(`status`),`sort_order`=VALUES(`sort_order`);

-- 演示租户 813599：同步 4 个既有任务关卡，并补齐 10 个新关卡
UPDATE focus_level l JOIN focus_level m ON m.tenant_id='000000' AND m.level_code=l.level_code
SET l.level_name=m.level_name, l.dimensions=m.dimensions, l.difficulty=m.difficulty, l.play_desc=m.play_desc,
    l.duration_sec=m.duration_sec, l.age_range=m.age_range, l.asset_version=m.asset_version, l.game_type=m.game_type,
    l.status=m.status, l.sort_order=m.sort_order
WHERE l.tenant_id='813599' AND l.level_code IN ('LV-01','LV-02','LV-03','LV-04');

INSERT INTO focus_level (`id`,`tenant_id`,`level_code`,`level_name`,`dimensions`,`difficulty`,`play_desc`,`duration_sec`,`age_range`,`asset_version`,`game_type`,`status`,`sort_order`,`remark`,`del_flag`,`create_time`) VALUES
(2135233999000000005,'813599','LV-05','记忆方格·动物回家','P-EM,S-SP','2','小动物们亮起来啦，记住它们的位置，等藏好后帮它们一张张回家。',210,'4-9','v2','memory_grid','1',5,'','0',NOW()),
(2135233999000000006,'813599','LV-06','记忆方格·彩虹挑战','P-EM,S-SP','3','彩虹卡片亮起更多啦，仔细记住每一张的位置，再按顺序找出来。',240,'5-10','v2','memory_grid','1',6,'','0',NOW()),
(2135233999000000007,'813599','LV-07','舒尔特方格·数字小火车','S-SP,P-EY','1','从数字 1 开始，按顺序轻轻点数字，把数字小火车慢慢开起来。',180,'4-8','v2','schulte_grid','1',7,'','0',NOW()),
(2135233999000000008,'813599','LV-08','舒尔特方格·彩色星球','S-SP,P-EY','2','数字藏在彩色星球方格中，按 1 到 9 的顺序把它们一一点亮。',210,'4-9','v2','schulte_grid','1',8,'','0',NOW()),
(2135233999000000009,'813599','LV-09','舒尔特方格·数字冲刺','S-SP,P-EY','3','方格里的数字更多了，保持专注，按顺序又快又准地点完它们。',240,'5-10','v2','schulte_grid','1',9,'','0',NOW()),
(2135233999000000010,'813599','LV-10','听音辨图·农场音乐会','P-EY,S-CO','1','听一听语音说的是什么，在农场图片卡片中找出对应的物品并点击。',180,'4-8','v2','sound_match','1',10,'','0',NOW()),
(2135233999000000011,'813599','LV-11','听音辨图·乐器小乐队','P-EY,P-SI','2','小乐队开始演奏啦，听清物品名称，再找出对应的图片卡片。',210,'4-9','v2','sound_match','1',11,'','0',NOW()),
(2135233999000000012,'813599','LV-12','听音辨图·森林音乐会','P-EY,P-SI','3','森林音乐会里声音更多了，仔细听清楚再选择对应的图片。',240,'5-10','v2','sound_match','1',12,'','0',NOW()),
(2135233999000000013,'813599','LV-13','节奏红绿灯·稳稳出发','S-SC,P-EM','1','看到绿灯亮起就轻轻点一下，看到红灯亮起就停一停，手放好先不点。',180,'4-8','v2','go_nogo','1',13,'','0',NOW()),
(2135233999000000014,'813599','LV-14','节奏红绿灯·森林小路','S-SC,P-EM','2','走过森林小路，绿灯亮时点一下前进，红灯亮时停下来等一等。',210,'4-9','v2','go_nogo','1',14,'','0',NOW())
ON DUPLICATE KEY UPDATE `level_name`=VALUES(`level_name`),`dimensions`=VALUES(`dimensions`),`difficulty`=VALUES(`difficulty`),`play_desc`=VALUES(`play_desc`),`duration_sec`=VALUES(`duration_sec`),`age_range`=VALUES(`age_range`),`asset_version`=VALUES(`asset_version`),`game_type`=VALUES(`game_type`),`status`=VALUES(`status`),`sort_order`=VALUES(`sort_order`);
