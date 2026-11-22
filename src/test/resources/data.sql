INSERT INTO students (id,name,kana_name,nickname,email,area,age,sex,remark,is_deleted) VALUES
	 (1,'山田太郎','ヤマダタロウ','タロー','taro.yamada@example.com','大阪府',25,'男性','備考欄を更新しました',0),
	 (2,'佐藤花子','サトウハナコ','ハナ','hanako.sato@example.com','兵庫県',31,'女性',NULL,0),
	 (3,'鈴木一郎','スズキイチロウ','イチ','ichiro.suzuki@example.com','京都府',42,'男性','',1),
	 (4,'高橋美咲','タカハシミサキ',NULL,'misaki.takahashi@example.com','東京都',28,'女性',NULL,0),
	 (5,'田中健太','タナカケンタ','ケン','kenta.tanaka@example.com','愛知県',35,'男性',NULL,0),
	 (6,'伊藤さくら','イトウサクラ','さくちゃん','sakura.ito@example.com','福岡県',22,'女性',NULL,0),
	 (7,'渡辺大輔','ワタナベダイスケ',NULL,'daisuke.watanabe@example.com',NULL,50,'男性',NULL,0),
	 (8,'中村優','ナカムラユウ','ユウ','yu.nakamura@example.com','北海道',19,'その他',NULL,0),
	 (9,'小林真由美','コバヤシマユミ','マユ','mayumi.kobayashi@example.com','広島県',46,'女性',NULL,0),
	 (10,'加藤翔','カトウショウ','ショウ','sho.kato@example.com','宮城県',27,'男性','',0),
   (12,'山口光一','ヤマグチコウイチ','コウ','koichi.yamaguchi@example.com','奈良県',40,'男性','',0),
	 (13,'佐藤玉男','サトウタマオ','タマ','tamao@example.co.jp','青森県',55,'男性','',0),
	 (14,'村上隆','ムラカミタカシ','タカシ','takashi@example.com','北海道',41,'男性','',1),
	 (16,'山本健一','ヤマモトケンイチ','ケン坊','kenich.yamamoto@example.com','兵庫県',33,'男性','REST APIで新規登録',0),
	 (19,'中尾学','ナカオマナブ','マナブ','manabu.nakao@example.com','富山県',43,'女性よりの男性','REST APIで新規登録',0),
	 (21,'尾崎隆','オザキタカシ','タカシ','ozaki.takashi@example.com','和歌山県',23,'男性','REST APIで新規登録',0);


INSERT INTO students_courses (id,student_id,course_name,course_start_at,course_end_at) VALUES
	 (1,1,'Javaコース','2026-04-01 00:00:00','2026-09-30 00:00:00'),
	 (2,1,'AWSフルコース','2026-07-01 00:00:00','2026-12-31 00:00:00'),
	 (3,1,'AIエンジニア育成コース','2026-11-01 00:00:00',NULL),
	 (4,2,'Web制作コース','2026-05-01 00:00:00','2026-10-31 00:00:00'),
	 (5,2,'Webマーケティングコース','2026-08-01 00:00:00',NULL),
	 (6,3,'Javaコース','2026-06-01 00:00:00',NULL),
	 (7,4,'フロントエンドコース','2026-03-01 00:00:00','2026-08-31 00:00:00'),
	 (8,4,'Web制作コース','2026-09-01 00:00:00',NULL),
	 (9,5,'AWSフルコース','2026-07-01 00:00:00',NULL),
	 (10,6,'Web制作コース','2026-02-01 00:00:00','2026-07-31 00:00:00'),
	 (11,6,'フロントエンドコース','2026-05-01 00:00:00','2026-10-31 00:00:00'),
	 (12,6,'Webマーケティングコース','2026-10-01 00:00:00',NULL),
	 (13,7,'AIエンジニア育成コース','2026-09-01 00:00:00',NULL),
	 (14,8,'Javaコース','2026-04-01 00:00:00','2026-09-30 00:00:00'),
	 (15,8,'AIエンジニア育成コース','2026-10-01 00:00:00',NULL),
	 (16,9,'Webマーケティングコース','2026-06-01 00:00:00',NULL),
	 (17,10,'AIエンジニア育成コース','2026-08-01 00:00:00',NULL),
	 (19,12,'AWSフルコース','2026-11-02 15:48:00',NULL),
	 (20,13,'Javaコース','2026-11-03 17:34:50',NULL),
	 (21,14,'AIエンジニア育成コース','2026-11-03 17:40:49',NULL),
	 (23,16,'Javaコース','2026-11-06 12:27:43',NULL),
	 (24,19,'Javaコース','2026-11-06 15:50:08',NULL),
	 (26,21,'Javaコース','2026-11-07 22:58:53','2027-11-07 22:58:53');


-- 申込状況（id は 101 から始め、コースの id とわざと違う数字にしている）
INSERT INTO students_courses_status (id,student_course_id,status) VALUES
	 (101,1,'COMPLETED'),
	 (102,2,'IN_PROGRESS'),
	 (103,3,'CONFIRMED'),
	 (104,4,'COMPLETED'),
	 (105,5,'IN_PROGRESS'),
	 (106,6,'TEMPORARY'),
	 (107,7,'COMPLETED'),
	 (108,8,'IN_PROGRESS'),
	 (109,9,'IN_PROGRESS'),
	 (110,10,'COMPLETED'),
	 (111,11,'COMPLETED'),
	 (112,12,'CONFIRMED'),
	 (113,13,'IN_PROGRESS'),
	 (114,14,'COMPLETED'),
	 (115,15,'CONFIRMED'),
	 (116,16,'IN_PROGRESS'),
	 (117,17,'IN_PROGRESS'),
	 (118,19,'TEMPORARY'),
	 (119,20,'TEMPORARY'),
	 (120,21,'TEMPORARY'),
	 (121,23,'TEMPORARY'),
	 (122,24,'TEMPORARY'),
	 (123,26,'TEMPORARY');

-- id を指定して登録したので、次の自動採番が既存の最大値の次から始まるようにする
ALTER TABLE students ALTER COLUMN id RESTART WITH 22;
ALTER TABLE students_courses ALTER COLUMN id RESTART WITH 27;
ALTER TABLE students_courses_status ALTER COLUMN id RESTART WITH 124;
