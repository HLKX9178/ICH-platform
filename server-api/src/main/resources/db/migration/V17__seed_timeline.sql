-- ============================================================
-- V17 · 时空卡种子
--
-- 三个示范项目各给 3–4 个节点，答辩时详情页的「时空」模块开箱有内容。
-- 龙泉青瓷是草稿（前台不可见），种子照给：一旦发布，时间轴立即可用。
--
-- 坐标一律 GCJ-02，与 heritage_project.origin_* 同一坐标系统，
-- 混用 WGS-84 会让点位偏几百米（方案 §13.2 的实现要点）。
-- 配图是占位路径，与本项目其它种子一致，答辩前替换为真实图。
-- ============================================================

-- 苏绣：起源 → 明代闺阁绣 → 清末仿真绣 → 当代入名录
insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '宋代', '约 1086 年', '双面绣雏形出现',
       '苏州吴县一带出现双面绣，正反两面纹样相同、针脚不露，是苏绣区别于其它绣种的关键技法。',
       120.585300, 31.298900, '/files/demo/timeline-suxiu-1.jpg', 0
from heritage_project p
where p.name = '苏绣'
  and not exists (select 1 from project_timeline_event e where e.project_id = p.id);

insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '明代', '16 世纪', '闺阁绣兴起，画绣合流',
       '吴门画派影响下，绣娘以名家画作为稿，针法从装饰走向写实，苏绣开始与文人审美绑定。',
       120.585300, 31.298900, '/files/demo/timeline-suxiu-2.jpg', 1
from heritage_project p
where p.name = '苏绣';

insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '清末', '1904 年', '沈寿与仿真绣',
       '沈寿以"仿真绣"改良传统针法，作品在海外获奖，苏绣首次以独立工艺身份进入国际视野。',
       120.890000, 32.010000, '/files/demo/timeline-suxiu-3.jpg', 2
from heritage_project p
where p.name = '苏绣';

insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '当代', '2006 年', '列入国家级非遗名录',
       '苏绣列入第一批国家级非物质文化遗产代表性项目名录，苏州刺绣研究所为申报单位。',
       120.585300, 31.298900, '/files/demo/timeline-suxiu-4.jpg', 3
from heritage_project p
where p.name = '苏绣';

-- 昆曲：昆山腔 → 魏良辅水磨腔 → 牡丹亭 → 人类非遗
insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '元代', '元末明初', '昆山腔形成',
       '顾坚等人在昆山一带改良当地腔调，形成昆山腔，为后来昆曲的声腔基础。',
       120.980000, 31.385000, '/files/demo/timeline-kunqu-1.jpg', 0
from heritage_project p
where p.name = '昆曲'
  and not exists (select 1 from project_timeline_event e where e.project_id = p.id);

insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '明代', '嘉靖年间', '魏良辅改良水磨腔',
       '魏良辅吸收北曲与民间小调，创"水磨腔"，唱腔细腻婉转，昆曲自此确立了"百戏之祖"的地位。',
       121.100000, 31.450000, '/files/demo/timeline-kunqu-2.jpg', 1
from heritage_project p
where p.name = '昆曲';

insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '明末', '1598 年', '《牡丹亭》问世',
       '汤显祖完成《牡丹亭》，昆曲从清唱走向完整戏曲形态，成为文人写作与舞台演出共同的载体。',
       116.360000, 27.950000, '/files/demo/timeline-kunqu-3.jpg', 2
from heritage_project p
where p.name = '昆曲';

insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '当代', '2001 年', '列入人类非遗代表作',
       '昆曲被联合国教科文组织列入首批"人类口头和非物质遗产代表作"，是中国首个入选项目。',
       120.980000, 31.385000, '/files/demo/timeline-kunqu-4.jpg', 3
from heritage_project p
where p.name = '昆曲';

-- 龙泉青瓷：三国两晋 → 南宋粉青 → 当代入名录
insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '三国两晋', '公元 3 世纪', '龙泉窑始烧',
       '龙泉一带开始烧制青瓷，胎质坚致、釉层较薄，是浙江青瓷体系向南延伸的起点。',
       119.140000, 28.070000, '/files/demo/timeline-celadon-1.jpg', 0
from heritage_project p
where p.name = '龙泉青瓷'
  and not exists (select 1 from project_timeline_event e where e.project_id = p.id);

insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '南宋', '12 世纪', '粉青釉与梅子青成熟',
       '南宋龙泉窑烧出粉青、梅子青两种典型釉色，釉层肥厚如玉，被后世视为青瓷审美的顶点。',
       119.140000, 28.070000, '/files/demo/timeline-celadon-2.jpg', 1
from heritage_project p
where p.name = '龙泉青瓷';

insert into project_timeline_event (project_id, era, year_label, title, description, lng, lat, image_url, sort_order)
select p.id, '当代', '2009 年', '列入人类非遗代表作',
       '龙泉青瓷传统烧制技艺列入联合国教科文组织人类非物质文化遗产代表作名录，是唯一入选的陶瓷类项目。',
       119.140000, 28.070000, '/files/demo/timeline-celadon-3.jpg', 2
from heritage_project p
where p.name = '龙泉青瓷';
