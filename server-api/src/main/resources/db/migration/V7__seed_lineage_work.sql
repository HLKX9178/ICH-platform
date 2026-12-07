-- ============================================================
-- V7 · 师承与作品演示数据
-- 目的：星图与作品页开箱有内容，不必先手工录入三个账号再互相关联
-- 结构：陈守拙（苏绣·平针）收两个徒弟，形成一派两支
--       沈青禾 → 平针一路，林砚秋 → 乱针一路，正好演示"同门分流"
-- 全部带 not exists 守卫，重复执行不会插重
-- ============================================================

-- ------------------------------------------------------------
-- 再加两个传承人账号（同一演示密码）
-- ------------------------------------------------------------

insert into account (username, password_hash, role, status)
values ('inheritor02', '$2a$10$jymM2Tt.yJwn6pgB0LkGsewOdzPsfYAKVuvR9kRNfmPDKoeRoq2lu', 'INHERITOR', 'ENABLED'),
       ('inheritor03', '$2a$10$jymM2Tt.yJwn6pgB0LkGsewOdzPsfYAKVuvR9kRNfmPDKoeRoq2lu', 'INHERITOR', 'ENABLED')
on conflict (username) do nothing;

insert into inheritor_profile (account_id, real_name, gender, birth_date, region_code,
                               practice_years, bio, honors, style_school, audit_status, reviewed_at)
select id, '沈青禾', 'FEMALE', date '1985-07-21', '320500', 22,
       '师从陈守拙，专攻平针与虚实针，题材多为江南草木。',
       '市级非遗代表性传承人', '苏绣·平针', 'PASSED', now()
from account
where username = 'inheritor02'
on conflict (account_id) do nothing;

insert into inheritor_profile (account_id, real_name, gender, birth_date, region_code,
                               practice_years, bio, honors, style_school, audit_status, reviewed_at)
select id, '林砚秋', 'MALE', date '1990-11-02', '320500', 15,
       '师从陈守拙，后自研乱针绣，以水巷光影见长。',
       null, '苏绣·乱针', 'PASSED', now()
from account
where username = 'inheritor03'
on conflict (account_id) do nothing;

insert into inheritor_field (inheritor_id, field_code)
select p.id, 'EMBROIDERY'
from inheritor_profile p
         join account a on a.id = p.account_id
where a.username in ('inheritor02', 'inheritor03')
on conflict (inheritor_id, field_code) do nothing;

-- ------------------------------------------------------------
-- 师承：一名师父、两名徒弟
-- ------------------------------------------------------------

insert into lineage_relation (master_id, apprentice_id, start_year, relation_note)
select m.id, s.id, 2012, '入室弟子，随师学平针十二年'
from inheritor_profile m,
     inheritor_profile s,
     account ma,
     account sa
where m.account_id = ma.id and ma.username = 'inheritor01'
  and s.account_id = sa.id and sa.username = 'inheritor02'
  and not exists (select 1 from lineage_relation l where l.master_id = m.id and l.apprentice_id = s.id);

insert into lineage_relation (master_id, apprentice_id, start_year, relation_note)
select m.id, s.id, 2016, '后自辟乱针一路，与师姐风格分岔'
from inheritor_profile m,
     inheritor_profile s,
     account ma,
     account sa
where m.account_id = ma.id and ma.username = 'inheritor01'
  and s.account_id = sa.id and sa.username = 'inheritor03'
  and not exists (select 1 from lineage_relation l where l.master_id = m.id and l.apprentice_id = s.id);

-- ------------------------------------------------------------
-- 作品：两件已通过、一件待审核（用于后台审核队列演示）
-- ------------------------------------------------------------

insert into work (inheritor_id, project_id, title, cover, summary, description,
                  is_representative, audit_status, reviewer_id, reviewed_at)
select i.id, p.id, '双面绣·猫', '/files/demo/work-suxiu-cat.jpg',
       '同一块底料两面异色，正反皆可观',
       '<p>双面绣要求针脚藏于两线之间，起落针不能露头。此件耗时十一个月。</p>',
       true, 'PASSED', a.id, now()
from inheritor_profile i,
     account ia,
     heritage_project p,
     account a
where i.account_id = ia.id and ia.username = 'inheritor01'
  and p.name = '苏绣'
  and a.username = 'admin'
  and not exists (select 1 from work w where w.title = '双面绣·猫' and w.inheritor_id = i.id);

insert into work (inheritor_id, project_id, title, cover, summary, description,
                  is_representative, audit_status, reviewer_id, reviewed_at)
select i.id, p.id, '平针绣·荷花', '/files/demo/work-suxiu-lotus.jpg',
       '以平针分层退晕，花瓣由深至浅过渡',
       '<p>荷花瓣尖用深绯，向花心逐层减针，共九层色阶。</p>',
       true, 'PASSED', a.id, now()
from inheritor_profile i,
     account ia,
     heritage_project p,
     account a
where i.account_id = ia.id and ia.username = 'inheritor02'
  and p.name = '苏绣'
  and a.username = 'admin'
  and not exists (select 1 from work w where w.title = '平针绣·荷花' and w.inheritor_id = i.id);

insert into work (inheritor_id, project_id, title, cover, summary, description,
                  is_representative, audit_status)
select i.id, p.id, '乱针绣·水巷', '/files/demo/work-suxiu-alley.jpg',
       '交叉乱针堆叠出水汽与光影',
       '<p>以长短交叉针模拟水面的碎光，是乱针绣的典型用法。</p>',
       false, 'PENDING'
from inheritor_profile i,
     account ia,
     heritage_project p
where i.account_id = ia.id and ia.username = 'inheritor03'
  and p.name = '苏绣'
  and not exists (select 1 from work w where w.title = '乱针绣·水巷' and w.inheritor_id = i.id);

-- ------------------------------------------------------------
-- 双面绣·猫的图集与热点
-- ------------------------------------------------------------

insert into work_image (work_id, url, caption, sort_order)
select w.id, '/files/demo/work-suxiu-cat-1.jpg', '正面·卧猫', 0
from work w
where w.title = '双面绣·猫'
  and not exists (select 1 from work_image wi where wi.work_id = w.id and wi.url = '/files/demo/work-suxiu-cat-1.jpg');

insert into work_image (work_id, url, caption, sort_order)
select w.id, '/files/demo/work-suxiu-cat-2.jpg', '背面·异色猫', 1
from work w
where w.title = '双面绣·猫'
  and not exists (select 1 from work_image wi where wi.work_id = w.id and wi.url = '/files/demo/work-suxiu-cat-2.jpg');

insert into work_hotspot (work_id, x_percent, y_percent, title, description, sort_order)
select w.id, 42.50, 38.00, '猫眼·接针', '瞳孔用接针层层压色，需在 0.5 毫米内换四种线', 0
from work w
where w.title = '双面绣·猫'
  and not exists (select 1 from work_hotspot h where h.work_id = w.id and h.title = '猫眼·接针');

insert into work_hotspot (work_id, x_percent, y_percent, title, description, sort_order)
select w.id, 68.00, 61.50, '猫须·滚针', '须线只用一根丝，滚针走出弧度后不再回针', 1
from work w
where w.title = '双面绣·猫'
  and not exists (select 1 from work_hotspot h where h.work_id = w.id and h.title = '猫须·滚针');
