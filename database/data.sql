INSERT INTO campus_user(id,nickname) VALUES (1,'小周'),(2,'小林'),(3,'小陈'),(4,'阿宁'),(5,'小夏')
ON DUPLICATE KEY UPDATE id=campus_user.id;

INSERT INTO book(id,seller_id,title,author,course,category,quality,price,note,artwork,published_at) VALUES
(20,2,'高等数学（上册）','陆远舟','高等数学','专业教材','九成新',18.00,'前两章有少量铅笔笔记，习题页干净，附一张公式索引。','bk01',CURRENT_TIMESTAMP(3) - INTERVAL 35 MINUTE),
(19,3,'海风来信','夏初','当代文学','文学小说','八成新',12,'书口微微泛黄，没有折页。夹着一枚随书的纸质书签。','bk02',CURRENT_TIMESTAMP(3) - INTERVAL 70 MINUTE),
(18,4,'设计的秩序','方可言','设计基础','艺术设计','九成新',32,'图版色彩完整，内页无涂写。封底有一点摩擦。','bk03',CURRENT_TIMESTAMP(3) - INTERVAL 105 MINUTE),
(17,5,'数据结构与算法','程一川','数据结构','专业教材','九成新',25,'用 C++ 讲解，图和例题比较多。只有目录有勾画。','bk04',CURRENT_TIMESTAMP(3) - INTERVAL 140 MINUTE),
(16,2,'山野观察笔记','周南溪','自然观察','其他','八成新',16.50,'彩色插图，软皮装帧。书角略有压痕，附植物索引。','bk05',CURRENT_TIMESTAMP(3) - INTERVAL 175 MINUTE),
(15,4,'英语六级词汇精讲','闻思远','大学英语','考试考证','八成新',15,'前四个单元的重点词有标记，附录和测试页没有写过。','bk06',CURRENT_TIMESTAMP(3) - INTERVAL 210 MINUTE),
(14,1,'城市与日常','顾宁','城市社会学','人文社科','九成新',22,'课堂读物，只有扉页写过名字，其他页面干净。','bk07',CURRENT_TIMESTAMP(3) - INTERVAL 245 MINUTE),
(13,3,'线性代数图解','宋一鸣','线性代数','专业教材','全新',21,'多买了一本，未使用。配套练习也在书后。','bk08',CURRENT_TIMESTAMP(3) - INTERVAL 280 MINUTE),
(12,5,'长街落日','叶舟','现代文学','文学小说','七成新',9.90,'短篇小说集。封面有轻微折痕，不影响阅读。','bk09',CURRENT_TIMESTAMP(3) - INTERVAL 315 MINUTE),
(11,2,'色彩构成手册','林千禾','色彩构成','艺术设计','九成新',28,'含配色练习和多张色卡，书脊及内页完整。','bk10',CURRENT_TIMESTAMP(3) - INTERVAL 350 MINUTE),
(10,1,'计算机网络基础','许平川','计算机网络','专业教材','八成新',19,'章节末有几道例题写了解题步骤，其余完整。','bk11',CURRENT_TIMESTAMP(3) - INTERVAL 385 MINUTE),
(9,3,'月下短篇集','温乔','创意写作','文学小说','九成新',13,'封面是磨砂纸，内页干净，适合睡前阅读。','bk12',CURRENT_TIMESTAMP(3) - INTERVAL 420 MINUTE),
(8,5,'经济学入门','舒云生','经济学原理','人文社科','七成新',11,'书脊稍软，重点章节有蓝色下划线。','bk13',CURRENT_TIMESTAMP(3) - INTERVAL 455 MINUTE),
(7,4,'考研数学例题集','齐北辰','考研数学','考试考证','九成新',29,'解析分册保存完整，有几页贴过便利贴。','bk14',CURRENT_TIMESTAMP(3) - INTERVAL 490 MINUTE),
(6,2,'草木四季','顾小棠','植物学','其他','全新',24,'一本小开本植物图鉴，带原装书衣。','bk15',CURRENT_TIMESTAMP(3) - INTERVAL 525 MINUTE),
(5,3,'大学物理实验','秦星野','大学物理','专业教材','八成新',13.80,'实验原理有荧光笔标注，表格空白。','bk16',CURRENT_TIMESTAMP(3) - INTERVAL 560 MINUTE),
(4,4,'雾里的灯塔','白榆','文学鉴赏','文学小说','八成新',14,'短篇故事，扉页有日期，其余页面整洁。','bk17',CURRENT_TIMESTAMP(3) - INTERVAL 595 MINUTE),
(3,1,'字体的节奏','陶易','字体设计','艺术设计','九成新',26,'包含中西文字体排印练习，没有缺页。','bk18',CURRENT_TIMESTAMP(3) - INTERVAL 630 MINUTE),
(2,2,'数据库系统概论与实践','安明','数据库系统','专业教材','九成新',23.50,'第四章有随堂笔记，SQL 练习页是空白的。','bk19',CURRENT_TIMESTAMP(3) - INTERVAL 665 MINUTE),
(1,5,'校园观鸟指南','江小禾','生态学','其他','九成新',17,'有鸟类速查表，封面右下角有小折痕。','bk20',CURRENT_TIMESTAMP(3) - INTERVAL 700 MINUTE)
ON DUPLICATE KEY UPDATE id=book.id;

INSERT INTO reservation(id, book_id, buyer_id, placed_at, cancelled_at)
SELECT * FROM (SELECT 1 AS rid, 15 AS bid, 1 AS uid, CURRENT_TIMESTAMP(3) - INTERVAL 90 MINUTE AS start_time, CURRENT_TIMESTAMP(3) - INTERVAL 79 MINUTE AS end_time
UNION ALL SELECT 2,18,1,CURRENT_TIMESTAMP(3) - INTERVAL 51 MINUTE,NULL
UNION ALL SELECT 3,14,2,CURRENT_TIMESTAMP(3) - INTERVAL 40 MINUTE,NULL
UNION ALL SELECT 4,9,5,CURRENT_TIMESTAMP(3) - INTERVAL 39 MINUTE,NULL) AS seed
WHERE NOT EXISTS (SELECT 1 FROM reservation WHERE id=seed.rid);
