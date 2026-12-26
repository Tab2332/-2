
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `computer_rental` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `computer_rental`;
DROP TABLE IF EXISTS `announcement`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `announcement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `title` varchar(100) NOT NULL COMMENT '公告标题',
  `content` text NOT NULL COMMENT '公告内容',
  `pinned` tinyint NOT NULL DEFAULT '0' COMMENT '是否置顶：1是 0否',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1发布 0草稿',
  `view_count` int NOT NULL DEFAULT '0' COMMENT '浏览次数',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_announcement_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统公告表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `announcement` WRITE;
/*!40000 ALTER TABLE `announcement` DISABLE KEYS */;
INSERT INTO `announcement` VALUES (1,'联想拯救者 Y9000P 2024 新机到库，库存充足','同学们期待已久的 Y9000P 2024 已补充 12 台库存：i9-14900HX + 满血 RTX 4060 + 32GB 内存，2.5K 240Hz 电竞屏。日租金 129 元，押金 3000 元，支持 1 天起租与中途续租，欢迎在电脑列表页预约。',1,1,270,'2026-12-22 19:58:13','2026-12-22 19:58:13'),(2,'归还验机与押金退还规则说明','1. 租期届满前可在「我的订单」中一键申请归还，工作人员将在 1 个工作日内完成验收；\n2. 逾期归还按日租金的 1.5 倍/天收取逾期费用，从押金中扣除；\n3. 验收完成且无损坏扣款时，押金将按原支付方式退回（演示环境为模拟实时到账，真实渠道通常 1-3 个工作日）；\n4. 如对验收结果有异议，可在「服务中心」提交工单，客服会重新核对验机记录。',1,1,41,'2026-12-19 19:58:13','2026-12-19 19:58:13'),(3,'短期租赁更灵活：1 天起租，支持在线续租','无论是临时项目、社团活动还是期末周的论文与答辩，都可以按天租用高性能电脑。租赁期间如临时需要延长使用，在订单页选择「申请续租」，支付续租费用后应还日期自动顺延，无需重新下单。',0,1,70,'2026-12-15 19:58:13','2026-12-15 19:58:13'),(4,'客服中心上线：咨询、报修、投诉一站处理','使用中遇到任何问题，都可以在「服务中心」提交工单并关联对应订单。常见问题可先查看帮助中心，专属客服会在工作时间内尽快回复。',0,1,253,'2026-12-11 19:58:13','2026-12-11 19:58:13'),(5,'【草稿】元旦假期门店营业时间调整','元旦假期期间线下门店营业时间调整为 10:00-18:00，线上预约与支付功能不受影响。',0,0,123,'2026-12-21 19:58:13','2026-12-21 19:58:13');
/*!40000 ALTER TABLE `announcement` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `computer`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `computer` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '电脑ID',
  `name` varchar(100) NOT NULL COMMENT '电脑名称',
  `brand` varchar(50) NOT NULL COMMENT '品牌',
  `model` varchar(100) DEFAULT NULL COMMENT '型号',
  `category_id` bigint NOT NULL COMMENT '分类ID',
  `cpu` varchar(100) DEFAULT NULL COMMENT '处理器',
  `gpu` varchar(100) DEFAULT NULL COMMENT '显卡',
  `ram` varchar(50) DEFAULT NULL COMMENT '内存',
  `storage` varchar(100) DEFAULT NULL COMMENT '存储',
  `screen` varchar(100) DEFAULT NULL COMMENT '屏幕',
  `os` varchar(50) DEFAULT NULL COMMENT '操作系统',
  `description` text COMMENT '详细介绍',
  `image` varchar(255) DEFAULT '/images/pc-01.svg' COMMENT '展示图片',
  `daily_rent` decimal(10,2) NOT NULL COMMENT '日租金（元/天）',
  `deposit` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '押金（元）',
  `original_price` decimal(10,2) DEFAULT NULL COMMENT '市场参考价（元）',
  `tags` varchar(255) DEFAULT NULL COMMENT '标签，逗号分隔',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1上架 0下架',
  `rent_count` int NOT NULL DEFAULT '0' COMMENT '累计租赁次数',
  `view_count` int NOT NULL DEFAULT '0' COMMENT '浏览次数',
  `rating` decimal(2,1) NOT NULL DEFAULT '5.0' COMMENT '综合评分',
  `review_count` int NOT NULL DEFAULT '0' COMMENT '评价数量',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_computer_category` (`category_id`),
  KEY `idx_computer_status` (`status`),
  KEY `idx_computer_price` (`daily_rent`),
  KEY `idx_computer_rent_count` (`rent_count`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电脑信息表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `computer` WRITE;
/*!40000 ALTER TABLE `computer` DISABLE KEYS */;
INSERT INTO `computer` VALUES (1,'联想 ThinkPad X1 Carbon 2024','联想','21KC0001CD',3,'i7-1360P','Intel Iris Xe 核显','16GB LPDDR5','1TB NVMe SSD','14 英寸 2.8K OLED','Windows 11 专业版','Carbon 纤维机身仅重 1.12kg，2.8K OLED 屏幕色彩细腻。经典 ThinkPad 键盘配合指纹与面部识别，适合经常出差、需要长时间处理文档与表格的商务人士。','/images/pc-01.svg',69.00,2000.00,12999.00,'商务旗舰,超轻 1.12kg,长续航',1,2,298,5.0,1,'2026-11-03 19:58:12','2026-12-23 19:58:12'),(2,'Apple MacBook Air 13 M3','Apple','MRXV3CH/A',1,'Apple M3（8 核 CPU）','10 核 Apple GPU','16GB 统一内存','512GB SSD','13.6 英寸 Liquid 视网膜屏','macOS Sonoma','M3 芯片加持的轻薄本标杆，无风扇静音设计，最长 18 小时续航。适合学生、文字工作者、轻度剪辑与编程开发，体验 macOS 生态的高效与流畅。','/images/pc-02.svg',89.00,2500.00,8999.00,'macOS,18 小时续航,视频剪辑',1,3,149,5.0,2,'2026-11-20 19:58:12','2026-12-23 19:58:12'),(3,'Apple MacBook Pro 14 M3 Pro','Apple','MRX33CH/A',4,'Apple M3 Pro（11 核 CPU）','14 核 Apple GPU','18GB 统一内存','512GB SSD','14.2 英寸 Liquid 视网膜 XDR','macOS Sonoma','M3 Pro 芯片带来桌面级性能，XDR 屏幕支持 HDR 与广色域，配合 HDMI、SD 卡槽与 MagSafe 接口，是视频剪辑师、摄影师和开发者的移动工作站。','/images/pc-03.svg',149.00,4000.00,16999.00,'XDR 屏幕,专业创作,桌面级性能',1,2,472,5.0,2,'2026-11-09 19:58:12','2026-12-23 19:58:12'),(4,'联想 拯救者 Y9000P 2024','联想','83DF0002CD',2,'i9-14900HX','RTX 4060 8GB 满血版','32GB DDR5','1TB NVMe SSD','16 英寸 2.5K 240Hz','Windows 11','旗舰级性能释放，i9-14900HX 搭配 140W 满血 RTX 4060，2.5K 240Hz 电竞屏支持 G-Sync。无论是 3A 大作还是视频渲染都能从容应对，平台人气王。','/images/pc-04.svg',129.00,3000.00,9499.00,'满血 4060,240Hz 高刷,3A 大作',1,5,594,5.0,3,'2026-11-03 19:58:12','2026-12-23 19:58:12'),(5,'华硕 ROG 魔霸新锐 2024','华硕','G614JV',2,'R9 7940HX','RTX 4060 8GB','16GB DDR5','1TB NVMe SSD','16 英寸 2.5K 240Hz','Windows 11','ROG 经典电竞设计，A 面信仰灯可自定义灯效，CPU 采用液金导热，长时间游戏帧率稳定。适合追求个性与性能兼顾的玩家。','/images/pc-05.svg',109.00,2500.00,8999.00,'ROG 信仰灯,液金散热,电竞',1,3,415,4.5,2,'2026-11-05 19:58:12','2026-12-23 19:58:12'),(6,'惠普 暗影精灵 10','惠普','16-ah0002TX',2,'i7-14650HX','RTX 4060 8GB','16GB DDR5','1TB NVMe SSD','16.1 英寸 2.5K 240Hz','Windows 11','高性价比游戏本代表，2.5K 240Hz 屏幕与满功耗 RTX 4060 组合，散热模组经过重新设计，是学生党与入门玩家的首选。','/images/pc-06.svg',99.00,2000.00,7499.00,'高性价比,电竞入门,240Hz',1,4,370,4.7,3,'2026-11-07 19:58:12','2026-12-23 19:58:12'),(7,'戴尔 XPS 14','戴尔','XPS9440',1,'Intel Core Ultra 7 155H','RTX 4050 6GB','32GB LPDDR5X','1TB NVMe SSD','14.5 英寸 3.2K OLED 触控屏','Windows 11','CNC 铝合金一体成型机身，3.2K OLED 触控屏覆盖 100% DCI-P3 色域，兼顾轻薄与创作性能，适合设计师与商务精英。','/images/pc-07.svg',119.00,3000.00,13999.00,'OLED 触控,CNC 机身,创意设计',1,2,480,4.0,1,'2026-11-20 19:58:12','2026-12-23 19:58:12'),(8,'华为 MateBook X Pro 2024','华为','MCLG-16',3,'Intel Core Ultra 9 185H','Intel Arc 核显','32GB LPDDR5X','1TB SSD','14.2 英寸 3.1K 柔性 OLED','Windows 11','整机仅 980g，14.2 英寸 3.1K 柔性 OLED 屏幕观感通透。支持多屏协同与超级终端，是移动办公与差旅人士的轻薄之选。','/images/pc-08.svg',99.00,2500.00,11999.00,'980g 超轻,柔性 OLED,多屏协同',1,3,326,4.5,2,'2026-11-17 19:58:12','2026-12-23 19:58:12'),(9,'华硕 ProArt 创16 2024','华硕','H7604JV',4,'R9 8945HS','RTX 4070 8GB','32GB DDR5','1TB SSD','16 英寸 3.2K OLED 120Hz','Windows 11','专为创作者打造：3.2K 120Hz OLED 屏幕经过出厂校色，ASUS Dial 旋钮提升剪辑与绘图效率，RTX 4070 加速渲染与 AI 创作。','/images/pc-09.svg',169.00,4000.00,14999.00,'4K OLED,创作者工具,4070',1,3,478,5.0,2,'2026-11-22 19:58:12','2026-12-23 19:58:12'),(10,'苹果 Mac mini M4','Apple','MU9D3CH/A',5,'Apple M4（10 核 CPU）','10 核 Apple GPU','16GB 统一内存','512GB SSD','需自备显示器','macOS Sonoma','巴掌大小的机身蕴含 M4 芯片的强劲性能，前置接口方便插拔，运行安静。连接自己的显示器即可获得完整 macOS 桌面体验，适合宿舍与居家办公。','/images/pc-10.svg',59.00,1500.00,5999.00,'小巧机身,静音,高性价比',1,2,258,5.0,1,'2026-11-07 19:58:12','2026-12-23 19:58:12'),(11,'联想 拯救者刃 9000K 2024','联想','刃9000K-34IRZ',5,'i7-14700K','RTX 4070 Super 12GB','32GB DDR5','1TB SSD','需自备显示器','Windows 11','360 一体式水冷压制 i7-14700K，RTX 4070 Super 12GB 大显存轻松应对 2K 光追游戏与三维渲染。适合固定工位、宿舍与小型工作室。','/images/pc-11.svg',119.00,2500.00,10999.00,'台式旗舰,4070S,水冷散热',1,2,383,4.0,1,'2026-11-11 19:58:12','2026-12-23 19:58:12'),(12,'微软 Surface Laptop 7','微软','ZGP-00009',1,'高通骁龙 X Elite','Adreno 核显','16GB LPDDR5X','512GB SSD','13.8 英寸 PixelSense 120Hz 触控屏','Windows 11','骁龙 X Elite 平台带来长达 20 小时的续航表现，3:2 比例 120Hz 触控屏适合阅读与笔记，金属机身质感出色，是移动学习的理想伴侣。','/images/pc-12.svg',79.00,2000.00,8988.00,'ARM 架构,20 小时续航,触控屏',1,1,562,4.0,1,'2026-11-13 19:58:12','2026-12-23 19:58:12');
/*!40000 ALTER TABLE `computer` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `computer_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `computer_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` varchar(50) NOT NULL COMMENT '分类名称',
  `icon` varchar(20) DEFAULT '?' COMMENT '分类图标',
  `description` varchar(255) DEFAULT NULL COMMENT '分类描述',
  `sort` int NOT NULL DEFAULT '0' COMMENT '排序值，越小越靠前',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电脑分类表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `computer_category` WRITE;
/*!40000 ALTER TABLE `computer_category` DISABLE KEYS */;
INSERT INTO `computer_category` VALUES (1,'轻薄便携','💻','为移动办公与学习打造，兼顾性能与续航',1,'2026-10-24 19:58:12'),(2,'游戏电竞','🎮','满血显卡与高刷屏，畅玩 3A 大作与竞技游戏',2,'2026-10-24 19:58:12'),(3,'商务办公','💼','稳定可靠、接口齐全，适合企业办公与差旅',3,'2026-10-24 19:58:12'),(4,'设计创作','🎨','高色域屏幕与强劲性能，满足剪辑、建模与设计',4,'2026-10-24 19:58:12'),(5,'台式主机','🖥️','相同预算更强性能，适合固定工位与宿舍使用',5,'2026-10-24 19:58:12');
/*!40000 ALTER TABLE `computer_category` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `computer_favorite`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `computer_favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `computer_id` bigint NOT NULL COMMENT '电脑ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_favorite_user_computer` (`user_id`,`computer_id`),
  KEY `idx_favorite_computer` (`computer_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电脑收藏表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `computer_favorite` WRITE;
/*!40000 ALTER TABLE `computer_favorite` DISABLE KEYS */;
INSERT INTO `computer_favorite` VALUES (1,2,4,'2026-12-14 19:58:13'),(2,2,3,'2026-12-22 19:58:13'),(3,3,9,'2026-12-17 19:58:13'),(4,3,2,'2026-12-13 19:58:13'),(5,4,5,'2026-12-17 19:58:13');
/*!40000 ALTER TABLE `computer_favorite` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `computer_stock`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `computer_stock` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '库存ID',
  `computer_id` bigint NOT NULL COMMENT '电脑ID',
  `total` int NOT NULL DEFAULT '0' COMMENT '总库存',
  `available` int NOT NULL DEFAULT '0' COMMENT '可租数量',
  `rented` int NOT NULL DEFAULT '0' COMMENT '已租出数量',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stock_computer` (`computer_id`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电脑库存表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `computer_stock` WRITE;
/*!40000 ALTER TABLE `computer_stock` DISABLE KEYS */;
INSERT INTO `computer_stock` VALUES (1,1,8,7,1,'2026-12-23 19:58:13'),(2,2,10,9,1,'2026-12-23 19:58:13'),(3,3,4,3,0,'2026-12-23 19:58:13'),(4,4,12,10,1,'2026-12-23 19:58:13'),(5,5,6,5,1,'2026-12-23 19:58:13'),(6,6,10,9,0,'2026-12-23 19:58:13'),(7,7,5,4,1,'2026-12-23 19:58:13'),(8,8,8,7,0,'2026-12-23 19:58:13'),(9,9,4,3,1,'2026-12-23 19:58:13'),(10,10,6,5,1,'2026-12-23 19:58:13'),(11,11,5,4,1,'2026-12-23 19:58:13'),(12,12,7,6,0,'2026-12-23 19:58:13');
/*!40000 ALTER TABLE `computer_stock` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `faq`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `faq` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'FAQ ID',
  `question` varchar(200) NOT NULL COMMENT '问题',
  `answer` varchar(1000) NOT NULL COMMENT '解答',
  `sort` int NOT NULL DEFAULT '0' COMMENT '排序值',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1启用 0停用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='常见问题表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `faq` WRITE;
/*!40000 ALTER TABLE `faq` DISABLE KEYS */;
INSERT INTO `faq` VALUES (1,'押金什么时候退还？','归还验收完成且没有逾期、损坏等扣款后，押金会按原支付方式退回。演示环境为模拟实时到账，真实支付渠道通常需要 1-3 个工作日。',1,1,'2026-11-23 19:58:13','2026-11-23 19:58:13'),(2,'租金和押金怎么计算？','首付金额 = 日租金 × 租赁天数 + 押金。续租时只需支付「日租金 × 续租天数」，不重复收取押金；归还时押金扣除逾期费和损坏赔偿后多退少补。',2,1,'2026-11-23 19:58:13','2026-11-23 19:58:13'),(3,'逾期归还会怎么收费？','超过订单应还日期后，按「日租金 × 1.5 倍/天」收取逾期费用，在归还验收时从押金中扣除。建议到期前在订单页提前申请归还。',3,1,'2026-11-23 19:58:13','2026-11-23 19:58:13'),(4,'下单后多久需要完成支付？','订单创建后请在 30 分钟内完成支付，超时未支付的订单会被系统自动取消并释放库存，需要重新下单。',4,1,'2026-11-23 19:58:13','2026-11-23 19:58:13'),(5,'如何申请续租？','在「我的订单」中找到租赁中的订单，点击「申请续租」并选择续租天数，完成续租支付后应还日期会立即顺延。已逾期的订单需要先归还，不能续租。',5,1,'2026-11-23 19:58:13','2026-11-23 19:58:13'),(6,'可以提前归还吗？','可以。租赁中的订单随时可以申请归还，租金按订单约定的租赁天数计算，提前归还不退还未使用的租金。',6,1,'2026-11-23 19:58:13','2026-11-23 19:58:13'),(7,'电脑出现故障怎么办？','请在「服务中心」提交「故障报修」类型的工单并关联对应订单，描述故障现象。客服会协助远程排查，必要时安排换机或上门取件维修。',7,1,'2026-11-23 19:58:13','2026-11-23 19:58:13'),(8,'支持哪些支付方式？','当前系统提供支付宝、微信支付两种模拟支付方式，仅用于演示完整支付流程，不会产生真实扣款。',8,1,'2026-11-23 19:58:13','2026-11-23 19:58:13'),(9,'收到电脑后需要检查什么？','请第一时间检查外观、屏幕、接口和硬件配置是否与订单描述一致，并开机测试。如发现问题，请在 24 小时内联系客服处理。',9,1,'2026-11-23 19:58:13','2026-11-23 19:58:13');
/*!40000 ALTER TABLE `faq` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `maintenance_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `maintenance_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '维护记录ID',
  `computer_id` bigint NOT NULL COMMENT '电脑ID',
  `computer_name` varchar(100) DEFAULT NULL COMMENT '电脑名称（快照）',
  `type` tinyint NOT NULL DEFAULT '1' COMMENT '类型：1定期保养 2故障维修 3清洁消毒',
  `title` varchar(100) NOT NULL COMMENT '维护主题',
  `description` varchar(500) DEFAULT NULL COMMENT '维护说明',
  `cost` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '维护费用',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0处理中 1已完成',
  `handler` varchar(50) DEFAULT NULL COMMENT '处理人',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `finish_time` datetime DEFAULT NULL COMMENT '完成时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_maintenance_computer` (`computer_id`),
  KEY `idx_maintenance_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电脑维护记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `maintenance_record` WRITE;
/*!40000 ALTER TABLE `maintenance_record` DISABLE KEYS */;
INSERT INTO `maintenance_record` VALUES (1,4,'联想 拯救者 Y9000P 2024',1,'散热模组清灰与硅脂更换','对 3 号库存机进行深度清灰，更换信越 7921 硅脂，满载温度下降约 8℃。',120.00,1,'林致远','2026-12-17 19:58:13','2026-12-17 22:58:13','2026-12-17 19:58:13'),(2,2,'Apple MacBook Air 13 M3',3,'键盘与屏幕深度清洁消毒','使用专用清洁剂清洁键盘、触控板与屏幕，紫外消毒 15 分钟。',30.00,1,'林致远','2026-12-19 19:58:13','2026-12-19 20:58:13','2026-12-19 19:58:13'),(3,6,'惠普 暗影精灵 10',2,'风扇异响检测与轴承润滑','用户反馈高负载时风扇有轻微异响，已拆机检测并补充润滑脂，待 24 小时烤机测试。',80.00,0,'林致远','2026-12-23 12:58:13',NULL,'2026-12-23 12:58:13'),(4,1,'联想 ThinkPad X1 Carbon 2024',1,'电池健康度检测','电池循环 46 次，健康度 97%，各项指标正常。',0.00,1,'林致远','2026-12-14 19:58:13','2026-12-14 21:58:13','2026-12-14 19:58:13'),(5,5,'华硕 ROG 魔霸新锐 2024',2,'键盘背光局部失灵，更换排线','A 面键盘右侧背光不亮，已订购原厂排线，预计 2 天内完成更换。',150.00,0,'林致远','2026-12-22 19:58:13',NULL,'2026-12-22 19:58:13'),(6,11,'联想 拯救者刃 9000K 2024',3,'机箱除尘与风扇保养','台式主机内部除尘，检查水冷管路无渗漏。',40.00,1,'林致远','2026-12-11 19:58:13','2026-12-11 21:58:13','2026-12-11 19:58:13');
/*!40000 ALTER TABLE `maintenance_record` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `payment_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '支付记录ID',
  `payment_no` varchar(32) NOT NULL COMMENT '支付单号',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `order_no` varchar(32) NOT NULL COMMENT '订单编号',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `amount` decimal(10,2) NOT NULL COMMENT '金额（元）',
  `biz_type` tinyint NOT NULL COMMENT '业务类型：1订单支付 2续租支付 3退款',
  `pay_type` varchar(20) DEFAULT NULL COMMENT '支付方式：ALIPAY / WECHAT',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0待支付 1成功 2已关闭',
  `trade_no` varchar(64) DEFAULT NULL COMMENT '模拟第三方交易号',
  `extend_days` int NOT NULL DEFAULT '0' COMMENT '续租天数（仅续租支付）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `pay_time` datetime DEFAULT NULL COMMENT '支付/退款完成时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_no` (`payment_no`),
  KEY `idx_payment_order` (`order_id`),
  KEY `idx_payment_user` (`user_id`),
  KEY `idx_payment_pay_time` (`pay_time`)
) ENGINE=InnoDB AUTO_INCREMENT=62 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `payment_record` WRITE;
/*!40000 ALTER TABLE `payment_record` DISABLE KEYS */;
INSERT INTO `payment_record` VALUES (1,'PAY202611251339440011',1,'RO202611250001',2,3645.00,1,'ALIPAY',1,'SIM20261125133944001',0,'订单租金及押金','2026-11-25 13:39:44','2026-11-25 13:42:44'),(2,'PAY202612011506200022',1,'RO202611250001',2,3000.00,3,'REFUND',1,'SIMRF20261201150620002',0,'归还验收完成，退还押金','2026-12-01 15:06:20','2026-12-01 15:06:20'),(3,'PAY202611271403230033',2,'RO202611270002',3,5043.00,1,'ALIPAY',1,'SIM20261127140323003',0,'订单租金及押金','2026-11-27 14:03:23','2026-11-27 14:06:23'),(4,'PAY202612041058000044',2,'RO202611270002',3,447.00,2,'ALIPAY',1,'SIM20261204105800004',3,'续租 3 天','2026-12-04 10:58:00','2026-12-04 11:00:00'),(5,'PAY202612081600420055',2,'RO202611270002',3,4000.00,3,'REFUND',1,'SIMRF20261208160042005',0,'归还验收完成，退还押金','2026-12-08 16:00:42','2026-12-08 16:00:42'),(6,'PAY202611291118140066',3,'RO202611290003',4,2396.00,1,'ALIPAY',1,'SIM20261129111814006',0,'订单租金及押金','2026-11-29 11:18:14','2026-11-29 11:21:14'),(7,'PAY202612051534200077',3,'RO202611290003',4,1851.50,3,'REFUND',1,'SIMRF20261205153420007',0,'归还验收完成，退还押金（已扣逾期费 148.50 元、损坏赔偿 0.00 元）','2026-12-05 15:34:20','2026-12-05 15:34:20'),(8,'PAY202612011219050088',4,'RO202612010004',5,2414.00,1,'ALIPAY',1,'SIM20261201121905008',0,'订单租金及押金','2026-12-01 12:19:05','2026-12-01 12:22:05'),(9,'PAY202612081643360099',4,'RO202612010004',5,2000.00,3,'REFUND',1,'SIMRF20261208164336009',0,'归还验收完成，退还押金','2026-12-08 16:43:36','2026-12-08 16:43:36'),(10,'PAY202612031457260100',5,'RO202612030005',6,2995.00,1,'ALIPAY',1,'SIM20261203145726010',0,'订单租金及押金','2026-12-03 14:57:26','2026-12-03 15:00:26'),(11,'PAY202612091455130111',5,'RO202612030005',6,2500.00,3,'REFUND',1,'SIMRF20261209145513011',0,'归还验收完成，退还押金','2026-12-09 14:55:13','2026-12-09 14:55:13'),(12,'PAY202612051300170122',6,'RO202612050006',2,2936.00,1,'ALIPAY',1,'SIM20261205130017012',0,'订单租金及押金','2026-12-05 13:00:17','2026-12-05 13:03:17'),(13,'PAY202612101639210133',6,'RO202612050006',2,2500.00,3,'REFUND',1,'SIMRF20261210163921013',0,'归还验收完成，退还押金','2026-12-10 16:39:21','2026-12-10 16:39:21'),(14,'PAY202612071019070144',7,'RO202612070007',7,5014.00,1,'ALIPAY',1,'SIM20261207101907014',0,'订单租金及押金','2026-12-07 10:19:07','2026-12-07 10:22:07'),(15,'PAY202612141452570155',7,'RO202612070007',7,4000.00,3,'REFUND',1,'SIMRF20261214145257015',0,'归还验收完成，退还押金','2026-12-14 14:52:57','2026-12-14 14:52:57'),(16,'PAY202612091248390166',8,'RO202612090008',3,3476.00,1,'ALIPAY',1,'SIM20261209124839016',0,'订单租金及押金','2026-12-09 12:48:39','2026-12-09 12:51:39'),(17,'PAY202612141630010177',8,'RO202612090008',3,2800.00,3,'REFUND',1,'SIMRF20261214163001017',0,'归还验收完成，退还押金（已扣逾期费 0.00 元、损坏赔偿 200.00 元）','2026-12-14 16:30:01','2026-12-14 16:30:01'),(18,'PAY202612101126380188',9,'RO202612100009',4,1677.00,1,'ALIPAY',1,'SIM20261210112638018',0,'订单租金及押金','2026-12-10 11:26:38','2026-12-10 11:29:38'),(19,'PAY202612141534520199',9,'RO202612100009',4,1500.00,3,'REFUND',1,'SIMRF20261214153452019',0,'归还验收完成，退还押金','2026-12-14 15:34:52','2026-12-14 15:34:52'),(20,'PAY202612121402170200',10,'RO202612120010',5,2856.00,1,'ALIPAY',1,'SIM20261212140217020',0,'订单租金及押金','2026-12-12 14:02:17','2026-12-12 14:05:17'),(21,'PAY202612171549000211',10,'RO202612120010',5,2500.00,3,'REFUND',1,'SIMRF20261217154900021',0,'归还验收完成，退还押金','2026-12-17 15:49:00','2026-12-17 15:49:00'),(22,'PAY202612131037180222',11,'RO202612130011',6,2857.00,1,'ALIPAY',1,'SIM20261213103718022',0,'订单租金及押金','2026-12-13 10:37:18','2026-12-13 10:40:18'),(23,'PAY202612171601560233',11,'RO202612130011',6,2500.00,3,'REFUND',1,'SIMRF20261217160156023',0,'归还验收完成，退还押金','2026-12-17 16:01:56','2026-12-17 16:01:56'),(24,'PAY202612141636590244',12,'RO202612140012',2,2767.00,1,'ALIPAY',1,'SIM20261214163659024',0,'订单租金及押金','2026-12-14 16:36:59','2026-12-14 16:39:59'),(25,'PAY202612181542250255',12,'RO202612140012',2,2500.00,3,'REFUND',1,'SIMRF20261218154225025',0,'归还验收完成，退还押金','2026-12-18 15:42:25','2026-12-18 15:42:25'),(26,'PAY202612151424560266',13,'RO202612150013',7,4447.00,1,'ALIPAY',1,'SIM20261215142456026',0,'订单租金及押金','2026-12-15 14:24:56','2026-12-15 14:27:56'),(27,'PAY202612191430130277',13,'RO202612150013',7,4000.00,3,'REFUND',1,'SIMRF20261219143013027',0,'归还验收完成，退还押金','2026-12-19 14:30:13','2026-12-19 14:30:13'),(28,'PAY202612161821330288',14,'RO202612160014',5,3258.00,1,'ALIPAY',1,'SIM20261216182133028',0,'订单租金及押金','2026-12-16 18:21:33','2026-12-16 18:24:33'),(29,'PAY202612191513310299',14,'RO202612160014',5,3000.00,3,'REFUND',1,'SIMRF20261219151331029',0,'归还验收完成，退还押金','2026-12-19 15:13:31','2026-12-19 15:13:31'),(30,'PAY202612171438420300',15,'RO202612170015',4,2158.00,1,'ALIPAY',1,'SIM20261217143842030',0,'订单租金及押金','2026-12-17 14:38:42','2026-12-17 14:41:42'),(31,'PAY202612201640420311',15,'RO202612170015',4,2000.00,3,'REFUND',1,'SIMRF20261220164042031',0,'归还验收完成，退还押金','2026-12-20 16:40:42','2026-12-20 16:40:42'),(32,'PAY202612181538350322',16,'RO202612180016',3,4338.00,1,'ALIPAY',1,'SIM20261218153835032',0,'订单租金及押金','2026-12-18 15:38:35','2026-12-18 15:41:35'),(33,'PAY202612211524020333',16,'RO202612180016',3,4000.00,3,'REFUND',1,'SIMRF20261221152402033',0,'归还验收完成，退还押金','2026-12-21 15:24:02','2026-12-21 15:24:02'),(34,'PAY202612191130460344',17,'RO202612190017',6,2198.00,1,'ALIPAY',1,'SIM20261219113046034',0,'订单租金及押金','2026-12-19 11:30:46','2026-12-19 11:33:46'),(35,'PAY202612221602250355',17,'RO202612190017',6,2000.00,3,'REFUND',1,'SIMRF20261222160225035',0,'归还验收完成，退还押金','2026-12-22 16:02:25','2026-12-22 16:02:25'),(36,'PAY202612111821150366',18,'RO202612110018',6,3516.00,1,'ALIPAY',1,'SIM20261211182115036',0,'订单租金及押金','2026-12-11 18:21:15','2026-12-11 18:24:15'),(37,'PAY202612161639370377',18,'RO202612110018',6,3000.00,3,'REFUND',1,'SIMRF20261216163937037',0,'归还验收完成，退还押金','2026-12-16 16:39:37','2026-12-16 16:39:37'),(38,'PAY202612021755150388',19,'RO202612020019',4,2936.00,1,'ALIPAY',1,'SIM20261202175515038',0,'订单租金及押金','2026-12-02 17:55:15','2026-12-02 17:58:15'),(39,'PAY202612071619270399',19,'RO202612020019',4,2500.00,3,'REFUND',1,'SIMRF20261207161927039',0,'归还验收完成，退还押金','2026-12-07 16:19:27','2026-12-07 16:19:27'),(40,'PAY202612081505000400',20,'RO202612080020',7,2797.00,1,'ALIPAY',1,'SIM20261208150500040',0,'订单租金及押金','2026-12-08 15:05:00','2026-12-08 15:08:00'),(41,'PAY202612121438230411',20,'RO202612080020',7,2500.00,3,'REFUND',1,'SIMRF20261212143823041',0,'归还验收完成，退还押金','2026-12-12 14:38:23','2026-12-12 14:38:23'),(42,'PAY202612081510160422',21,'RO202612080021',2,2198.00,1,'ALIPAY',1,'SIM20261208151016042',0,'订单租金及押金','2026-12-08 15:10:16','2026-12-08 15:13:16'),(43,'PAY202612111618570433',21,'RO202612080021',2,2000.00,3,'REFUND',1,'SIMRF20261211161857043',0,'归还验收完成，退还押金','2026-12-11 16:18:57','2026-12-11 16:18:57'),(44,'PAY202612171736380444',22,'RO202612170022',2,2828.00,1,'WECHAT',1,'SIM20261217173638044',0,'订单租金及押金','2026-12-17 17:36:38','2026-12-17 17:41:38'),(45,'PAY202612191344250455',23,'RO202612190023',4,4290.00,1,'WECHAT',1,'SIM20261219134425045',0,'订单租金及押金','2026-12-19 13:44:25','2026-12-19 13:49:25'),(46,'PAY202612201058360466',24,'RO202612200024',7,5183.00,1,'WECHAT',1,'SIM20261220105836046',0,'订单租金及押金','2026-12-20 10:58:36','2026-12-20 11:03:36'),(47,'PAY202612211641140477',25,'RO202612210025',6,3690.00,1,'WECHAT',1,'SIM20261221164114047',0,'订单租金及押金','2026-12-21 16:41:14','2026-12-21 16:46:14'),(48,'PAY202612081105300488',26,'RO202612080026',5,3568.00,1,'WECHAT',1,'SIM20261208110530048',0,'订单租金及押金','2026-12-08 11:05:30','2026-12-08 11:10:30'),(49,'PAY202612221124540499',27,'RO202612220027',3,5380.00,1,'WECHAT',1,'SIM20261222112454049',0,'订单租金及押金','2026-12-22 11:24:54','2026-12-22 11:29:54'),(50,'PAY202612151842290500',28,'RO202612150028',4,3045.00,1,'ALIPAY',1,'SIM20261215184229050',0,'订单租金及押金','2026-12-15 18:42:29','2026-12-15 18:48:29'),(51,'PAY202612161206150511',29,'RO202612160029',2,1795.00,1,'ALIPAY',1,'SIM20261216120615051',0,'订单租金及押金','2026-12-16 12:06:15','2026-12-16 12:12:15'),(52,'PAY202612231458120522',30,'RO202612230030',5,2495.00,1,'ALIPAY',1,'SIM20261223145812052',0,'订单租金及押金','2026-12-23 14:58:13','2026-12-23 15:02:13'),(53,'PAY202612231758120533',31,'RO202612230031',7,3193.00,1,'ALIPAY',1,'SIM20261223175812053',0,'订单租金及押金','2026-12-23 17:58:13','2026-12-23 18:02:13'),(54,'PAY202612231858120544',32,'RO202612230032',6,4290.00,1,'ALIPAY',1,'SIM20261223185812054',0,'订单租金及押金','2026-12-23 18:58:13','2026-12-23 19:02:13'),(55,'PAY202612231950120555',33,'RO202612230033',7,4447.00,1,NULL,0,NULL,0,'订单租金及押金','2026-12-23 19:50:13',NULL),(56,'PAY202612231946120566',34,'RO202612230034',4,2316.00,1,NULL,0,NULL,0,'订单租金及押金','2026-12-23 19:46:13',NULL),(57,'PAY202612111512510577',35,'RO202612110035',2,3357.00,1,'WECHAT',1,'SIM20261211151251057',0,'订单租金及押金','2026-12-11 15:12:51','2026-12-11 15:17:51'),(58,'PAY202612111602510588',35,'RO202612110035',2,3357.00,3,'REFUND',1,'SIMRF20261211160251058',0,'订单取消，全额退款','2026-12-11 16:02:51','2026-12-11 16:02:51'),(59,'PAY202612141522180599',36,'RO202612140036',3,3516.00,1,NULL,2,NULL,0,'订单已取消，支付关闭','2026-12-14 15:22:18',NULL),(60,'PAY202612171612300600',37,'RO202612170037',4,4447.00,1,'ALIPAY',1,'SIM20261217161230060',0,'订单租金及押金','2026-12-17 16:12:30','2026-12-17 16:16:30'),(61,'PAY202612171812300611',37,'RO202612170037',4,4447.00,3,'REFUND',1,'SIMRF20261217181230061',0,'审核未通过，全额退款','2026-12-17 18:12:30','2026-12-17 18:12:30');
/*!40000 ALTER TABLE `payment_record` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `rental_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rental_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no` varchar(32) NOT NULL COMMENT '订单编号',
  `user_id` bigint NOT NULL COMMENT '下单用户ID',
  `computer_id` bigint NOT NULL COMMENT '电脑ID',
  `computer_name` varchar(100) NOT NULL COMMENT '电脑名称（快照）',
  `computer_image` varchar(255) DEFAULT NULL COMMENT '电脑图片（快照）',
  `daily_rent` decimal(10,2) NOT NULL COMMENT '日租金（快照）',
  `deposit` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '单台押金（快照）',
  `days` int NOT NULL COMMENT '租赁天数',
  `start_date` date NOT NULL COMMENT '起租日期',
  `end_date` date NOT NULL COMMENT '应还日期',
  `rent_amount` decimal(10,2) NOT NULL COMMENT '租金总额',
  `deposit_amount` decimal(10,2) NOT NULL COMMENT '押金总额',
  `total_amount` decimal(10,2) NOT NULL COMMENT '首付总额（租金+押金）',
  `renew_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '续租追加租金',
  `renew_count` int NOT NULL DEFAULT '0' COMMENT '续租次数',
  `receiver_name` varchar(50) NOT NULL COMMENT '收货人',
  `receiver_phone` varchar(20) NOT NULL COMMENT '收货电话',
  `receiver_address` varchar(255) NOT NULL COMMENT '收货地址',
  `remark` varchar(255) DEFAULT NULL COMMENT '下单备注',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0待支付 1待审核 2租赁中 3待归还 4已完成 5已取消 6已拒绝',
  `reject_reason` varchar(255) DEFAULT NULL COMMENT '审核拒绝原因',
  `cancel_reason` varchar(255) DEFAULT NULL COMMENT '取消原因',
  `pay_time` datetime DEFAULT NULL COMMENT '支付完成时间',
  `approve_time` datetime DEFAULT NULL COMMENT '审核通过时间',
  `return_apply_time` datetime DEFAULT NULL COMMENT '申请归还时间',
  `finish_time` datetime DEFAULT NULL COMMENT '订单完成时间',
  `cancel_time` datetime DEFAULT NULL COMMENT '取消/拒绝时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_user` (`user_id`),
  KEY `idx_order_computer` (`computer_id`),
  KEY `idx_order_status` (`status`),
  KEY `idx_order_create_time` (`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=38 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租赁订单表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `rental_order` WRITE;
/*!40000 ALTER TABLE `rental_order` DISABLE KEYS */;
INSERT INTO `rental_order` VALUES (1,'RO202611250001',2,4,'联想 拯救者 Y9000P 2024','/images/pc-04.svg',129.00,3000.00,5,'2026-11-26','2026-12-01',645.00,3000.00,3645.00,0.00,0,'数码玩家小张','13800138001','北京市海淀区中关村大街 27 号院 3 号楼 502',NULL,4,NULL,NULL,'2026-11-25 13:42:44','2026-11-25 14:39:44','2026-12-01 10:06:20','2026-12-01 15:06:20',NULL,'2026-11-25 13:39:44','2026-12-01 15:06:20'),(2,'RO202611270002',3,3,'Apple MacBook Pro 14 M3 Pro','/images/pc-03.svg',149.00,4000.00,7,'2026-11-28','2026-12-08',1043.00,4000.00,5043.00,447.00,1,'自由设计师李思','13800138002','上海市杨浦区邯郸路 220 号 8 栋 201',NULL,4,NULL,NULL,'2026-11-27 14:06:23','2026-11-27 15:03:23','2026-12-08 11:00:42','2026-12-08 16:00:42',NULL,'2026-11-27 14:03:23','2026-12-08 16:00:42'),(3,'RO202611290003',4,6,'惠普 暗影精灵 10','/images/pc-06.svg',99.00,2000.00,4,'2026-11-30','2026-12-04',396.00,2000.00,2396.00,0.00,0,'电竞少年王五','13800138003','广东省深圳市南山区科技园科苑路 15 号 A 座 1108',NULL,4,NULL,NULL,'2026-11-29 11:21:14','2026-11-29 12:18:14','2026-12-05 10:34:20','2026-12-05 15:34:20',NULL,'2026-11-29 11:18:14','2026-12-05 15:34:20'),(4,'RO202612010004',5,1,'联想 ThinkPad X1 Carbon 2024','/images/pc-01.svg',69.00,2000.00,6,'2026-12-02','2026-12-08',414.00,2000.00,2414.00,0.00,0,'研究生陈晨','13800138004','浙江省杭州市西湖区文三路 478 号华星时代广场 2 幢 606',NULL,4,NULL,NULL,'2026-12-01 12:22:05','2026-12-01 13:19:05','2026-12-08 11:43:36','2026-12-08 16:43:36',NULL,'2026-12-01 12:19:05','2026-12-08 16:43:36'),(5,'RO202612030005',6,8,'华为 MateBook X Pro 2024','/images/pc-08.svg',99.00,2500.00,5,'2026-12-04','2026-12-09',495.00,2500.00,2995.00,0.00,0,'创业团队赵敏','13800138005','江苏省南京市鼓楼区汉口路 22 号 4 舍 312',NULL,4,NULL,NULL,'2026-12-03 15:00:26','2026-12-03 15:57:26','2026-12-09 09:55:13','2026-12-09 14:55:13',NULL,'2026-12-03 14:57:26','2026-12-09 14:55:13'),(6,'RO202612050006',2,5,'华硕 ROG 魔霸新锐 2024','/images/pc-05.svg',109.00,2500.00,4,'2026-12-06','2026-12-10',436.00,2500.00,2936.00,0.00,0,'数码玩家小张','13800138001','四川省成都市武侯区科华北路 65 号 1 单元 902',NULL,4,NULL,NULL,'2026-12-05 13:03:17','2026-12-05 14:00:17','2026-12-10 11:39:21','2026-12-10 16:39:21',NULL,'2026-12-05 13:00:17','2026-12-10 16:39:21'),(7,'RO202612070007',7,9,'华硕 ProArt 创16 2024','/images/pc-09.svg',169.00,4000.00,6,'2026-12-08','2026-12-14',1014.00,4000.00,5014.00,0.00,0,'摄影师刘洋','13800138006','北京市海淀区中关村大街 27 号院 3 号楼 502',NULL,4,NULL,NULL,'2026-12-07 10:22:07','2026-12-07 11:19:07','2026-12-14 09:52:57','2026-12-14 14:52:57',NULL,'2026-12-07 10:19:07','2026-12-14 14:52:57'),(8,'RO202612090008',3,7,'戴尔 XPS 14','/images/pc-07.svg',119.00,3000.00,4,'2026-12-10','2026-12-14',476.00,3000.00,3476.00,0.00,0,'自由设计师李思','13800138002','上海市杨浦区邯郸路 220 号 8 栋 201',NULL,4,NULL,NULL,'2026-12-09 12:51:39','2026-12-09 13:48:39','2026-12-14 11:30:01','2026-12-14 16:30:01',NULL,'2026-12-09 12:48:39','2026-12-14 16:30:01'),(9,'RO202612100009',4,10,'苹果 Mac mini M4','/images/pc-10.svg',59.00,1500.00,3,'2026-12-11','2026-12-14',177.00,1500.00,1677.00,0.00,0,'电竞少年王五','13800138003','广东省深圳市南山区科技园科苑路 15 号 A 座 1108',NULL,4,NULL,NULL,'2026-12-10 11:29:38','2026-12-10 12:26:38','2026-12-14 10:34:52','2026-12-14 15:34:52',NULL,'2026-12-10 11:26:38','2026-12-14 15:34:52'),(10,'RO202612120010',5,2,'Apple MacBook Air 13 M3','/images/pc-02.svg',89.00,2500.00,4,'2026-12-13','2026-12-17',356.00,2500.00,2856.00,0.00,0,'研究生陈晨','13800138004','浙江省杭州市西湖区文三路 478 号华星时代广场 2 幢 606',NULL,4,NULL,NULL,'2026-12-12 14:05:17','2026-12-12 15:02:17','2026-12-17 10:49:00','2026-12-17 15:49:00',NULL,'2026-12-12 14:02:17','2026-12-17 15:49:00'),(11,'RO202612130011',6,11,'联想 拯救者刃 9000K 2024','/images/pc-11.svg',119.00,2500.00,3,'2026-12-14','2026-12-17',357.00,2500.00,2857.00,0.00,0,'创业团队赵敏','13800138005','江苏省南京市鼓楼区汉口路 22 号 4 舍 312',NULL,4,NULL,NULL,'2026-12-13 10:40:18','2026-12-13 11:37:18','2026-12-17 11:01:56','2026-12-17 16:01:56',NULL,'2026-12-13 10:37:18','2026-12-17 16:01:56'),(12,'RO202612140012',2,2,'Apple MacBook Air 13 M3','/images/pc-02.svg',89.00,2500.00,3,'2026-12-15','2026-12-18',267.00,2500.00,2767.00,0.00,0,'数码玩家小张','13800138001','四川省成都市武侯区科华北路 65 号 1 单元 902',NULL,4,NULL,NULL,'2026-12-14 16:39:59','2026-12-14 17:36:59','2026-12-18 10:42:25','2026-12-18 15:42:25',NULL,'2026-12-14 16:36:59','2026-12-18 15:42:25'),(13,'RO202612150013',7,3,'Apple MacBook Pro 14 M3 Pro','/images/pc-03.svg',149.00,4000.00,3,'2026-12-16','2026-12-19',447.00,4000.00,4447.00,0.00,0,'摄影师刘洋','13800138006','北京市海淀区中关村大街 27 号院 3 号楼 502',NULL,4,NULL,NULL,'2026-12-15 14:27:56','2026-12-15 15:24:56','2026-12-19 09:30:13','2026-12-19 14:30:13',NULL,'2026-12-15 14:24:56','2026-12-19 14:30:13'),(14,'RO202612160014',5,4,'联想 拯救者 Y9000P 2024','/images/pc-04.svg',129.00,3000.00,2,'2026-12-17','2026-12-19',258.00,3000.00,3258.00,0.00,0,'研究生陈晨','13800138004','上海市杨浦区邯郸路 220 号 8 栋 201',NULL,4,NULL,NULL,'2026-12-16 18:24:33','2026-12-16 19:21:33','2026-12-19 10:13:31','2026-12-19 15:13:31',NULL,'2026-12-16 18:21:33','2026-12-19 15:13:31'),(15,'RO202612170015',4,12,'微软 Surface Laptop 7','/images/pc-12.svg',79.00,2000.00,2,'2026-12-18','2026-12-20',158.00,2000.00,2158.00,0.00,0,'电竞少年王五','13800138003','广东省深圳市南山区科技园科苑路 15 号 A 座 1108',NULL,4,NULL,NULL,'2026-12-17 14:41:42','2026-12-17 15:38:42','2026-12-20 11:40:42','2026-12-20 16:40:42',NULL,'2026-12-17 14:38:42','2026-12-20 16:40:42'),(16,'RO202612180016',3,9,'华硕 ProArt 创16 2024','/images/pc-09.svg',169.00,4000.00,2,'2026-12-19','2026-12-21',338.00,4000.00,4338.00,0.00,0,'自由设计师李思','13800138002','浙江省杭州市西湖区文三路 478 号华星时代广场 2 幢 606',NULL,4,NULL,NULL,'2026-12-18 15:41:35','2026-12-18 16:38:35','2026-12-21 10:24:02','2026-12-21 15:24:02',NULL,'2026-12-18 15:38:35','2026-12-21 15:24:02'),(17,'RO202612190017',6,6,'惠普 暗影精灵 10','/images/pc-06.svg',99.00,2000.00,2,'2026-12-20','2026-12-22',198.00,2000.00,2198.00,0.00,0,'创业团队赵敏','13800138005','江苏省南京市鼓楼区汉口路 22 号 4 舍 312',NULL,4,NULL,NULL,'2026-12-19 11:33:46','2026-12-19 12:30:46','2026-12-22 11:02:25','2026-12-22 16:02:25',NULL,'2026-12-19 11:30:46','2026-12-22 16:02:25'),(18,'RO202612110018',6,4,'联想 拯救者 Y9000P 2024','/images/pc-04.svg',129.00,3000.00,4,'2026-12-12','2026-12-16',516.00,3000.00,3516.00,0.00,0,'创业团队赵敏','13800138005','四川省成都市武侯区科华北路 65 号 1 单元 902',NULL,4,NULL,NULL,'2026-12-11 18:24:15','2026-12-11 19:21:15','2026-12-16 11:39:37','2026-12-16 16:39:37',NULL,'2026-12-11 18:21:15','2026-12-16 16:39:37'),(19,'RO202612020019',4,5,'华硕 ROG 魔霸新锐 2024','/images/pc-05.svg',109.00,2500.00,4,'2026-12-03','2026-12-07',436.00,2500.00,2936.00,0.00,0,'电竞少年王五','13800138003','北京市海淀区中关村大街 27 号院 3 号楼 502',NULL,4,NULL,NULL,'2026-12-02 17:58:15','2026-12-02 18:55:15','2026-12-07 11:19:27','2026-12-07 16:19:27',NULL,'2026-12-02 17:55:15','2026-12-07 16:19:27'),(20,'RO202612080020',7,8,'华为 MateBook X Pro 2024','/images/pc-08.svg',99.00,2500.00,3,'2026-12-09','2026-12-12',297.00,2500.00,2797.00,0.00,0,'摄影师刘洋','13800138006','上海市杨浦区邯郸路 220 号 8 栋 201',NULL,4,NULL,NULL,'2026-12-08 15:08:00','2026-12-08 16:05:00','2026-12-12 09:38:23','2026-12-12 14:38:23',NULL,'2026-12-08 15:05:00','2026-12-12 14:38:23'),(21,'RO202612080021',2,6,'惠普 暗影精灵 10','/images/pc-06.svg',99.00,2000.00,2,'2026-12-09','2026-12-11',198.00,2000.00,2198.00,0.00,0,'数码玩家小张','13800138001','广东省深圳市南山区科技园科苑路 15 号 A 座 1108',NULL,4,NULL,NULL,'2026-12-08 15:13:16','2026-12-08 16:10:16','2026-12-11 11:18:57','2026-12-11 16:18:57',NULL,'2026-12-08 15:10:16','2026-12-11 16:18:57'),(22,'RO202612170022',2,1,'联想 ThinkPad X1 Carbon 2024','/images/pc-01.svg',69.00,2000.00,12,'2026-12-18','2026-12-30',828.00,2000.00,2828.00,0.00,0,'数码玩家小张','13800138001','浙江省杭州市西湖区文三路 478 号华星时代广场 2 幢 606',NULL,2,NULL,NULL,'2026-12-17 17:41:38','2026-12-17 19:36:38',NULL,NULL,NULL,'2026-12-17 17:36:38','2026-12-17 19:36:38'),(23,'RO202612190023',4,4,'联想 拯救者 Y9000P 2024','/images/pc-04.svg',129.00,3000.00,10,'2026-12-20','2026-12-30',1290.00,3000.00,4290.00,0.00,0,'电竞少年王五','13800138003','江苏省南京市鼓楼区汉口路 22 号 4 舍 312',NULL,2,NULL,NULL,'2026-12-19 13:49:25','2026-12-19 15:44:25',NULL,NULL,NULL,'2026-12-19 13:44:25','2026-12-19 15:44:25'),(24,'RO202612200024',7,9,'华硕 ProArt 创16 2024','/images/pc-09.svg',169.00,4000.00,7,'2026-12-21','2026-12-28',1183.00,4000.00,5183.00,0.00,0,'摄影师刘洋','13800138006','四川省成都市武侯区科华北路 65 号 1 单元 902',NULL,2,NULL,NULL,'2026-12-20 11:03:36','2026-12-20 12:58:36',NULL,NULL,NULL,'2026-12-20 10:58:36','2026-12-20 12:58:36'),(25,'RO202612210025',6,11,'联想 拯救者刃 9000K 2024','/images/pc-11.svg',119.00,2500.00,10,'2026-12-22','2027-01-01',1190.00,2500.00,3690.00,0.00,0,'创业团队赵敏','13800138005','北京市海淀区中关村大街 27 号院 3 号楼 502',NULL,2,NULL,NULL,'2026-12-21 16:46:14','2026-12-21 18:41:14',NULL,NULL,NULL,'2026-12-21 16:41:14','2026-12-21 18:41:14'),(26,'RO202612080026',5,2,'Apple MacBook Air 13 M3','/images/pc-02.svg',89.00,2500.00,12,'2026-12-09','2026-12-21',1068.00,2500.00,3568.00,0.00,0,'研究生陈晨','13800138004','上海市杨浦区邯郸路 220 号 8 栋 201',NULL,2,NULL,NULL,'2026-12-08 11:10:30','2026-12-08 13:05:30',NULL,NULL,NULL,'2026-12-08 11:05:30','2026-12-08 13:05:30'),(27,'RO202612220027',3,7,'戴尔 XPS 14','/images/pc-07.svg',119.00,3000.00,20,'2026-12-23','2027-01-12',2380.00,3000.00,5380.00,0.00,0,'自由设计师李思','13800138002','广东省深圳市南山区科技园科苑路 15 号 A 座 1108',NULL,2,NULL,NULL,'2026-12-22 11:29:54','2026-12-22 13:24:54',NULL,NULL,NULL,'2026-12-22 11:24:54','2026-12-22 13:24:54'),(28,'RO202612150028',4,5,'华硕 ROG 魔霸新锐 2024','/images/pc-05.svg',109.00,2500.00,5,'2026-12-16','2026-12-21',545.00,2500.00,3045.00,0.00,0,'电竞少年王五','13800138003','浙江省杭州市西湖区文三路 478 号华星时代广场 2 幢 606',NULL,3,NULL,NULL,'2026-12-15 18:48:29','2026-12-15 20:42:29','2026-12-23 14:58:13',NULL,NULL,'2026-12-15 18:42:29','2026-12-23 14:58:13'),(29,'RO202612160029',2,10,'苹果 Mac mini M4','/images/pc-10.svg',59.00,1500.00,5,'2026-12-17','2026-12-22',295.00,1500.00,1795.00,0.00,0,'数码玩家小张','13800138001','江苏省南京市鼓楼区汉口路 22 号 4 舍 312',NULL,3,NULL,NULL,'2026-12-16 12:12:15','2026-12-16 14:06:15','2026-12-23 14:58:13',NULL,NULL,'2026-12-16 12:06:15','2026-12-23 14:58:13'),(30,'RO202612230030',5,6,'惠普 暗影精灵 10','/images/pc-06.svg',99.00,2000.00,5,'2026-12-24','2026-12-29',495.00,2000.00,2495.00,0.00,0,'研究生陈晨','13800138004','四川省成都市武侯区科华北路 65 号 1 单元 902',NULL,1,NULL,NULL,'2026-12-23 15:02:13',NULL,NULL,NULL,NULL,'2026-12-23 14:58:13','2026-12-23 15:02:13'),(31,'RO202612230031',7,8,'华为 MateBook X Pro 2024','/images/pc-08.svg',99.00,2500.00,7,'2026-12-24','2026-12-31',693.00,2500.00,3193.00,0.00,0,'摄影师刘洋','13800138006','北京市海淀区中关村大街 27 号院 3 号楼 502',NULL,1,NULL,NULL,'2026-12-23 18:02:13',NULL,NULL,NULL,NULL,'2026-12-23 17:58:13','2026-12-23 18:02:13'),(32,'RO202612230032',6,4,'联想 拯救者 Y9000P 2024','/images/pc-04.svg',129.00,3000.00,10,'2026-12-24','2027-01-03',1290.00,3000.00,4290.00,0.00,0,'创业团队赵敏','13800138005','上海市杨浦区邯郸路 220 号 8 栋 201',NULL,1,NULL,NULL,'2026-12-23 19:02:13',NULL,NULL,NULL,NULL,'2026-12-23 18:58:13','2026-12-23 19:02:13'),(33,'RO202612230033',7,3,'Apple MacBook Pro 14 M3 Pro','/images/pc-03.svg',149.00,4000.00,3,'2026-12-24','2026-12-27',447.00,4000.00,4447.00,0.00,0,'摄影师刘洋','13800138006','广东省深圳市南山区科技园科苑路 15 号 A 座 1108',NULL,0,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-23 19:50:13','2026-12-23 19:50:13'),(34,'RO202612230034',4,12,'微软 Surface Laptop 7','/images/pc-12.svg',79.00,2000.00,4,'2026-12-24','2026-12-28',316.00,2000.00,2316.00,0.00,0,'电竞少年王五','13800138003','浙江省杭州市西湖区文三路 478 号华星时代广场 2 幢 606',NULL,0,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-23 19:46:13','2026-12-23 19:46:13'),(35,'RO202612110035',2,7,'戴尔 XPS 14','/images/pc-07.svg',119.00,3000.00,3,'2026-12-12','2026-12-15',357.00,3000.00,3357.00,0.00,0,'数码玩家小张','13800138001','江苏省南京市鼓楼区汉口路 22 号 4 舍 312',NULL,5,NULL,'行程变更，暂时不需要了','2026-12-11 15:17:51',NULL,NULL,NULL,'2026-12-11 16:02:51','2026-12-11 15:12:51','2026-12-11 16:02:51'),(36,'RO202612140036',3,4,'联想 拯救者 Y9000P 2024','/images/pc-04.svg',129.00,3000.00,4,'2026-12-15','2026-12-19',516.00,3000.00,3516.00,0.00,0,'自由设计师李思','13800138002','四川省成都市武侯区科华北路 65 号 1 单元 902',NULL,5,NULL,'用户主动取消订单',NULL,NULL,NULL,NULL,'2026-12-14 15:34:18','2026-12-14 15:22:18','2026-12-14 15:34:18'),(37,'RO202612170037',4,3,'Apple MacBook Pro 14 M3 Pro','/images/pc-03.svg',149.00,4000.00,3,'2026-12-18','2026-12-21',447.00,4000.00,4447.00,0.00,0,'电竞少年王五','13800138003','北京市海淀区中关村大街 27 号院 3 号楼 502',NULL,6,'学生认证信息与收货人不一致，请补充材料后重新下单',NULL,'2026-12-17 16:16:30',NULL,NULL,NULL,'2026-12-17 18:12:30','2026-12-17 16:12:30','2026-12-17 18:12:30');
/*!40000 ALTER TABLE `rental_order` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `return_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `return_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '归还记录ID',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `order_no` varchar(32) NOT NULL COMMENT '订单编号',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `computer_id` bigint NOT NULL COMMENT '电脑ID',
  `computer_name` varchar(100) DEFAULT NULL COMMENT '电脑名称（快照）',
  `apply_time` datetime NOT NULL COMMENT '用户申请归还时间',
  `finish_time` datetime DEFAULT NULL COMMENT '验收完成时间',
  `actual_return_date` date DEFAULT NULL COMMENT '实际归还日期',
  `overdue_days` int NOT NULL DEFAULT '0' COMMENT '逾期天数',
  `overdue_fee` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '逾期费用',
  `damage_fee` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '损坏赔偿费用',
  `deduct_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '押金扣减合计',
  `refund_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '实际退还押金',
  `extra_fee` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '押金不足需补缴金额',
  `inspect_note` varchar(500) DEFAULT NULL COMMENT '验收说明',
  `inspector` varchar(50) DEFAULT NULL COMMENT '验收人',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0待验收 1已完成',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_return_order` (`order_id`),
  KEY `idx_return_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='归还记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `return_record` WRITE;
/*!40000 ALTER TABLE `return_record` DISABLE KEYS */;
INSERT INTO `return_record` VALUES (1,1,'RO202611250001',2,4,'联想 拯救者 Y9000P 2024','2026-12-01 10:06:20','2026-12-01 15:06:20','2026-12-01',0,0.00,0.00,0.00,3000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-01 10:06:20'),(2,2,'RO202611270002',3,3,'Apple MacBook Pro 14 M3 Pro','2026-12-08 11:00:42','2026-12-08 16:00:42','2026-12-08',0,0.00,0.00,0.00,4000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-08 11:00:42'),(3,3,'RO202611290003',4,6,'惠普 暗影精灵 10','2026-12-05 10:34:20','2026-12-05 15:34:20','2026-12-05',1,148.50,0.00,148.50,1851.50,0.00,'外观完好，逾期 1 天，按规则收取逾期费。','林致远',1,'2026-12-05 10:34:20'),(4,4,'RO202612010004',5,1,'联想 ThinkPad X1 Carbon 2024','2026-12-08 11:43:36','2026-12-08 16:43:36','2026-12-08',0,0.00,0.00,0.00,2000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-08 11:43:36'),(5,5,'RO202612030005',6,8,'华为 MateBook X Pro 2024','2026-12-09 09:55:13','2026-12-09 14:55:13','2026-12-09',0,0.00,0.00,0.00,2500.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-09 09:55:13'),(6,6,'RO202612050006',2,5,'华硕 ROG 魔霸新锐 2024','2026-12-10 11:39:21','2026-12-10 16:39:21','2026-12-10',0,0.00,0.00,0.00,2500.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-10 11:39:21'),(7,7,'RO202612070007',7,9,'华硕 ProArt 创16 2024','2026-12-14 09:52:57','2026-12-14 14:52:57','2026-12-14',0,0.00,0.00,0.00,4000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-14 09:52:57'),(8,8,'RO202612090008',3,7,'戴尔 XPS 14','2026-12-14 11:30:01','2026-12-14 16:30:01','2026-12-14',0,0.00,200.00,200.00,2800.00,0.00,'外壳轻微磕碰，协商收取赔偿费用。','林致远',1,'2026-12-14 11:30:01'),(9,9,'RO202612100009',4,10,'苹果 Mac mini M4','2026-12-14 10:34:52','2026-12-14 15:34:52','2026-12-14',0,0.00,0.00,0.00,1500.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-14 10:34:52'),(10,10,'RO202612120010',5,2,'Apple MacBook Air 13 M3','2026-12-17 10:49:00','2026-12-17 15:49:00','2026-12-17',0,0.00,0.00,0.00,2500.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-17 10:49:00'),(11,11,'RO202612130011',6,11,'联想 拯救者刃 9000K 2024','2026-12-17 11:01:56','2026-12-17 16:01:56','2026-12-17',0,0.00,0.00,0.00,2500.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-17 11:01:56'),(12,12,'RO202612140012',2,2,'Apple MacBook Air 13 M3','2026-12-18 10:42:25','2026-12-18 15:42:25','2026-12-18',0,0.00,0.00,0.00,2500.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-18 10:42:25'),(13,13,'RO202612150013',7,3,'Apple MacBook Pro 14 M3 Pro','2026-12-19 09:30:13','2026-12-19 14:30:13','2026-12-19',0,0.00,0.00,0.00,4000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-19 09:30:13'),(14,14,'RO202612160014',5,4,'联想 拯救者 Y9000P 2024','2026-12-19 10:13:31','2026-12-19 15:13:31','2026-12-19',0,0.00,0.00,0.00,3000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-19 10:13:31'),(15,15,'RO202612170015',4,12,'微软 Surface Laptop 7','2026-12-20 11:40:42','2026-12-20 16:40:42','2026-12-20',0,0.00,0.00,0.00,2000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-20 11:40:42'),(16,16,'RO202612180016',3,9,'华硕 ProArt 创16 2024','2026-12-21 10:24:02','2026-12-21 15:24:02','2026-12-21',0,0.00,0.00,0.00,4000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-21 10:24:02'),(17,17,'RO202612190017',6,6,'惠普 暗影精灵 10','2026-12-22 11:02:25','2026-12-22 16:02:25','2026-12-22',0,0.00,0.00,0.00,2000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-22 11:02:25'),(18,18,'RO202612110018',6,4,'联想 拯救者 Y9000P 2024','2026-12-16 11:39:37','2026-12-16 16:39:37','2026-12-16',0,0.00,0.00,0.00,3000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-16 11:39:37'),(19,19,'RO202612020019',4,5,'华硕 ROG 魔霸新锐 2024','2026-12-07 11:19:27','2026-12-07 16:19:27','2026-12-07',0,0.00,0.00,0.00,2500.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-07 11:19:27'),(20,20,'RO202612080020',7,8,'华为 MateBook X Pro 2024','2026-12-12 09:38:23','2026-12-12 14:38:23','2026-12-12',0,0.00,0.00,0.00,2500.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-12 09:38:23'),(21,21,'RO202612080021',2,6,'惠普 暗影精灵 10','2026-12-11 11:18:57','2026-12-11 16:18:57','2026-12-11',0,0.00,0.00,0.00,2000.00,0.00,'外观与功能检查正常，配件齐全。','林致远',1,'2026-12-11 11:18:57'),(22,28,'RO202612150028',4,5,'华硕 ROG 魔霸新锐 2024','2026-12-23 14:58:13',NULL,NULL,0,0.00,0.00,0.00,0.00,0.00,NULL,NULL,0,'2026-12-23 14:58:13'),(23,29,'RO202612160029',2,10,'苹果 Mac mini M4','2026-12-23 14:58:13',NULL,NULL,0,0.00,0.00,0.00,0.00,0.00,NULL,NULL,0,'2026-12-23 14:58:13');
/*!40000 ALTER TABLE `return_record` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `review` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评价ID',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `computer_id` bigint NOT NULL COMMENT '电脑ID',
  `rating` tinyint NOT NULL COMMENT '评分 1-5',
  `content` varchar(1000) NOT NULL COMMENT '评价内容',
  `reply` varchar(500) DEFAULT NULL COMMENT '管理员回复',
  `reply_time` datetime DEFAULT NULL COMMENT '回复时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_order` (`order_id`),
  KEY `idx_review_computer` (`computer_id`),
  KEY `idx_review_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单评价表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `review` WRITE;
/*!40000 ALTER TABLE `review` DISABLE KEYS */;
INSERT INTO `review` VALUES (1,1,2,4,5,'性能释放很猛，2.5K 240Hz 打游戏非常丝滑，散热也压得住，下次还租。','感谢支持！Y9000P 一直是我们最受欢迎的机型，欢迎再次租赁。','2026-12-02 00:06:20','2026-12-01 18:06:20'),(2,2,3,3,5,'剪 4K 素材完全不卡，XDR 屏幕校色很准，中途续租了三天也很方便。',NULL,NULL,'2026-12-08 19:00:42'),(3,3,4,6,4,'性价比很高，就是归还晚了一天被收了逾期费，大家记得按时归还。','感谢评价，逾期费用按日租金的 1.5 倍计算，建议到期前提前申请归还哦。','2026-12-06 00:34:20','2026-12-05 18:34:20'),(4,4,5,1,5,'写论文和查资料很舒服，键盘手感一流，机身很轻，带去图书馆毫无压力。',NULL,NULL,'2026-12-08 19:43:36'),(5,5,6,8,5,'开会投屏和做 PPT 都很方便，980g 真的很轻，续航也够一天。',NULL,NULL,'2026-12-09 17:55:13'),(6,6,2,5,4,'ROG 的灯效很帅，帧数稳定，美中不足是风扇声音稍微有点大。',NULL,NULL,'2026-12-10 19:39:21'),(7,7,7,9,5,'修图调色太爽了，OLED 屏幕素质顶级，接口也齐全。',NULL,NULL,'2026-12-14 17:52:57'),(8,8,3,7,4,'整体质感很好，归还时发现外壳有轻微磕碰扣了 200 元，验收说明很清楚。','抱歉给您带来困扰，赔偿标准已在验机时拍照确认，感谢理解。','2026-12-15 01:30:01','2026-12-14 19:30:01'),(9,9,4,10,5,'小巧安静，性能超出预期，接上自己的显示器就是一台生产力工具。',NULL,NULL,'2026-12-14 18:34:52'),(10,10,5,2,5,'续航是真的顶，充满电一天不用带充电器，写代码也很流畅。',NULL,NULL,'2026-12-17 18:49:00'),(11,11,6,11,4,'4070S 做渲染很快，公司临时项目救急非常合适。',NULL,NULL,'2026-12-17 19:01:56'),(12,12,2,2,5,'第一次用 macOS，上手很快，轻便适合出差。',NULL,NULL,'2026-12-18 18:42:25'),(13,13,7,3,5,'外出拍摄时直接租一台修图，比带自己的电脑方便多了。',NULL,NULL,'2026-12-19 17:30:13'),(14,14,5,4,5,'宿舍里打游戏太香了，网课和游戏两不误。',NULL,NULL,'2026-12-19 18:13:31'),(15,15,4,12,4,'续航很长，触控屏顺滑，部分专业软件兼容性一般。',NULL,NULL,'2026-12-20 19:40:42'),(16,16,3,9,5,'第二次租了，依然稳定可靠。',NULL,NULL,'2026-12-21 18:24:02'),(17,17,6,6,5,'给团队实习生配的临时机器，性能完全够用，流程也很省心。',NULL,NULL,'2026-12-22 19:02:25'),(18,18,6,4,5,'团建活动租来打比赛，机器状态很好，客服响应也快。',NULL,NULL,'2026-12-16 19:39:37'),(19,19,4,5,5,'液金散热名不虚传，长时间游戏温度很稳。',NULL,NULL,'2026-12-07 19:19:27'),(20,20,7,8,4,'屏幕素质很好，轻度剪辑也够用。',NULL,NULL,'2026-12-12 17:38:23'),(21,21,2,6,5,'备用机首选，价格实惠。',NULL,NULL,'2026-12-11 19:18:57');
/*!40000 ALTER TABLE `review` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `service_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `ticket_id` bigint NOT NULL COMMENT '工单ID',
  `sender_type` tinyint NOT NULL COMMENT '发送方：1用户 2客服',
  `sender_id` bigint NOT NULL COMMENT '发送人ID',
  `content` varchar(1000) NOT NULL COMMENT '消息内容',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`id`),
  KEY `idx_message_ticket` (`ticket_id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客服工单消息表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `service_message` WRITE;
/*!40000 ALTER TABLE `service_message` DISABLE KEYS */;
INSERT INTO `service_message` VALUES (1,1,1,2,'你好，我租的 Y9000P 在玩大型游戏时风扇声音比较大，想问下是否正常？需要怎么处理？','2026-12-21 19:58:13'),(2,1,2,1,'您好，游戏本在满载运行时风扇转速较高属于正常现象。建议确认机器底部进风口没有被床单或桌面遮挡，并开启「均衡模式」使用。如果出现明显异响，可以预约到店检测或申请换机。','2026-12-21 20:23:13'),(3,1,1,2,'好的，垫高之后声音小了很多，谢谢！','2026-12-21 20:48:13'),(4,1,2,1,'不客气，后续有任何问题随时联系我们，祝使用愉快。','2026-12-21 20:58:13'),(5,2,1,3,'公司报销需要发票，请问续租支付的费用可以单独开票吗？需要提供哪些信息？','2026-12-23 16:58:13'),(6,3,1,4,'希望后续能上线电竞显示器的租赁，搭配台式主机一起租就更方便了。','2026-12-17 19:58:13'),(7,3,2,1,'感谢建议！电竞显示器租赁已在规划中，上线后会第一时间在公告中通知。','2026-12-17 23:58:13');
/*!40000 ALTER TABLE `service_message` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `service_ticket`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_ticket` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '工单ID',
  `ticket_no` varchar(32) NOT NULL COMMENT '工单编号',
  `user_id` bigint NOT NULL COMMENT '提交用户ID',
  `order_id` bigint DEFAULT NULL COMMENT '关联订单ID',
  `order_no` varchar(32) DEFAULT NULL COMMENT '关联订单编号',
  `type` tinyint NOT NULL DEFAULT '1' COMMENT '类型：1咨询 2报修 3投诉 4建议',
  `title` varchar(100) NOT NULL COMMENT '工单标题',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0待处理 1已回复 2已关闭',
  `last_message` varchar(255) DEFAULT NULL COMMENT '最近一条消息摘要',
  `last_time` datetime DEFAULT NULL COMMENT '最近消息时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ticket_no` (`ticket_no`),
  KEY `idx_ticket_user` (`user_id`),
  KEY `idx_ticket_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客服工单表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `service_ticket` WRITE;
/*!40000 ALTER TABLE `service_ticket` DISABLE KEYS */;
INSERT INTO `service_ticket` VALUES (1,'TK202612210001',2,NULL,NULL,2,'Y9000P 高负载时风扇声音偏大',1,'不客气，后续有任何问题随时联系我们，祝使用愉快。','2026-12-21 20:58:13','2026-12-21 19:58:13','2026-12-23 19:58:12'),(2,'TK202612230002',3,NULL,NULL,1,'续租的发票如何开具？',0,'续租的发票如何开具？','2026-12-23 16:58:13','2026-12-23 16:58:13','2026-12-23 16:58:13'),(3,'TK202612170003',4,NULL,NULL,4,'建议增加更多高刷电竞显示器',2,'感谢建议！电竞显示器租赁已在规划中，上线后会第一时间在公告中通知。','2026-12-17 23:58:13','2026-12-17 19:58:13','2026-12-23 19:58:12');
/*!40000 ALTER TABLE `service_ticket` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '登录用户名',
  `password` varchar(100) NOT NULL COMMENT 'BCrypt 加密密码',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `avatar` varchar(50) DEFAULT 'robot' COMMENT '预设头像标识',
  `gender` tinyint NOT NULL DEFAULT '0' COMMENT '性别：0未知 1男 2女',
  `role` varchar(20) NOT NULL DEFAULT 'USER' COMMENT '角色：USER / ADMIN',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1正常 0禁用',
  `last_login_time` datetime DEFAULT NULL COMMENT '最近登录时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_user_role` (`role`),
  KEY `idx_user_create_time` (`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (1,'admin','$2a$10$Gk1ddiUDWLRZ/Ju6pqQ84Ofe5j0AgGa66BD01IO8Czl7PEf4C.6Nq','林致远','13800000001','admin@geekrent.cn','robot',1,'ADMIN',1,'2026-08-26 19:58:12','2026-08-25 19:58:12','2026-08-25 19:58:12'),(2,'zhangsan','$2a$10$uH2Mnbdt3Ie0nmiA5Em1ZOfEuShlHEVoJKMSwXrbhUmFyKymECA/q','数码玩家小张','13800138001','zhangsan@example.com','fox',1,'USER',1,'2026-12-21 21:58:12','2026-11-07 19:58:12','2026-11-07 19:58:12'),(3,'lisi','$2a$10$MV3rm3xf3mzlaa1gwl2o1.opBg3onF4Nnqo10PNK2LeL2HJCUtjxm','自由设计师李思','13800138002','lisi@example.com','cat',2,'USER',1,'2026-12-23 04:58:12','2026-11-24 19:58:12','2026-11-24 19:58:12'),(4,'wangwu','$2a$10$hLDPtwM4E8ar0rxOzX8EoeMafV6ZNTPUoSrFBKRsQszVANuBW8KK.','电竞少年王五','13800138003','wangwu@example.com','panda',1,'USER',1,'2026-12-23 08:58:12','2026-12-06 19:58:12','2026-12-06 19:58:12'),(5,'chenchen','$2a$10$msf01Fd6/CCRGsHoVM2VPuUnCacrqViV9pnOoDxZefm0MdnrmhHQC','研究生陈晨','13800138004','chenchen@example.com','astronaut',2,'USER',1,'2026-12-21 23:58:12','2026-12-14 19:58:12','2026-12-14 19:58:12'),(6,'zhaomin','$2a$10$daaXnq/pynMNyFrAY7QuIOkzVRy7gGsg1CAv2kF3tJKDkwNTxap7.','创业团队赵敏','13800138005','zhaomin@example.com','tiger',2,'USER',1,'2026-12-23 15:58:12','2026-12-19 19:58:12','2026-12-19 19:58:12'),(7,'liuyang','$2a$10$ZtlOl1sHLOaGN9neIktMwOLt2LS/cUjptU0cgxiL4qxYX1pgVxAN6','摄影师刘洋','13800138006','liuyang@example.com','bear',1,'USER',1,'2026-12-23 14:58:12','2026-12-23 13:58:12','2026-12-23 13:58:12');
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

