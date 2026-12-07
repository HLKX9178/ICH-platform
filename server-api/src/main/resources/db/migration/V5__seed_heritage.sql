-- ============================================================
-- V5 · 非遗内容演示数据
-- 目的：让前台列表与详情开箱有内容，答辩时不必先手工录入
-- 全部带 not exists 守卫，重复执行不会插重
-- ============================================================

insert into heritage_category (name, icon, sort_order, description)
select '传统技艺', 'craft', 10, '刺绣、陶瓷、木作等手工技艺'
where not exists (select 1 from heritage_category where name = '传统技艺');

insert into heritage_category (name, icon, sort_order, description)
select '传统音乐', 'music', 20, '昆曲、古琴、民歌等'
where not exists (select 1 from heritage_category where name = '传统音乐');

insert into heritage_category (name, icon, sort_order, description)
select '传统美术', 'art', 30, '年画、剪纸、泥塑等'
where not exists (select 1 from heritage_category where name = '传统美术');

insert into heritage_category (name, icon, sort_order, description)
select '民俗', 'folk', 40, '节庆、礼仪、传统体育'
where not exists (select 1 from heritage_category where name = '民俗');

-- ------------------------------------------------------------
-- 已发布项目 2 个 + 草稿 1 个（草稿用于验证前台不可见）
-- ------------------------------------------------------------

insert into heritage_project (category_id, name, level, region_code, cover, summary, content,
                              publish_status, origin_lng, origin_lat, origin_era, created_by)
select c.id, '苏绣', 'NATIONAL', '320500',
       '/files/demo/suxiu-cover.jpg',
       '以针代笔、以线代墨的江南刺绣技艺',
       '<p>苏绣发源于苏州吴县一带，以针法精细、色彩雅致著称，双面绣为其代表。</p>',
       'PUBLISHED', 120.585300, 31.298900, '宋代', a.id
from heritage_category c, account a
where c.name = '传统技艺' and a.username = 'admin'
  and not exists (select 1 from heritage_project where name = '苏绣');

insert into heritage_project (category_id, name, level, region_code, cover, summary, content,
                              publish_status, origin_lng, origin_lat, origin_era, created_by)
select c.id, '昆曲', 'NATIONAL', '320500',
       '/files/demo/kunqu-cover.jpg',
       '被称为"百戏之祖"的古老声腔剧种',
       '<p>昆曲起源于元末明初的昆山，唱腔婉转，2001 年被列入人类口头和非物质遗产代表作。</p>',
       'PUBLISHED', 120.980000, 31.385000, '元代', a.id
from heritage_category c, account a
where c.name = '传统音乐' and a.username = 'admin'
  and not exists (select 1 from heritage_project where name = '昆曲');

insert into heritage_project (category_id, name, level, region_code, cover, summary, content,
                              publish_status, origin_lng, origin_lat, origin_era, created_by)
select c.id, '龙泉青瓷', 'PROVINCIAL', '331100',
       '/files/demo/celadon-cover.jpg',
       '釉色如玉的青瓷烧制技艺（草稿，前台不可见）',
       '<p>此条为草稿，用于验证前台只展示 PUBLISHED 的项目。</p>',
       'DRAFT', 119.140000, 28.070000, '宋代', a.id
from heritage_category c, account a
where c.name = '传统技艺' and a.username = 'admin'
  and not exists (select 1 from heritage_project where name = '龙泉青瓷');

-- ------------------------------------------------------------
-- 苏绣的媒体与传承人关联
-- ------------------------------------------------------------

insert into heritage_media (project_id, media_type, url, title, sort_order)
select p.id, 'IMAGE', '/files/demo/suxiu-1.jpg', '双面绣·猫', 0
from heritage_project p
where p.name = '苏绣'
  and not exists (select 1 from heritage_media m
                  where m.project_id = p.id and m.url = '/files/demo/suxiu-1.jpg');

insert into heritage_media (project_id, media_type, url, title, sort_order)
select p.id, 'IMAGE', '/files/demo/suxiu-2.jpg', '平针绣·荷花', 1
from heritage_project p
where p.name = '苏绣'
  and not exists (select 1 from heritage_media m
                  where m.project_id = p.id and m.url = '/files/demo/suxiu-2.jpg');

insert into project_inheritor (project_id, inheritor_id, sort_order)
select p.id, i.id, 0
from heritage_project p,
     inheritor_profile i,
     account a
where p.name = '苏绣'
  and i.account_id = a.id
  and a.username = 'inheritor01'
  and not exists (select 1 from project_inheritor pi
                  where pi.project_id = p.id and pi.inheritor_id = i.id);
