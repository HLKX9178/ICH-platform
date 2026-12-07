-- ============================================================
-- V14 · 互动演示数据
--
-- 每条都带 not exists 守卫，可重复执行。
-- 故意留一条"已判违规"的评论：前台列表要少一条、后台列表要能看到，
-- 演示时不用现场点"标记违规"也能讲清过滤规则。
-- ============================================================

-- ------------------------------------------------------------
-- 关注：user01 关注 陈守拙
-- ------------------------------------------------------------
insert into follow (account_id, inheritor_id)
select a.id, i.id
from account a,
     account ia,
     inheritor_profile i
where a.username = 'user01'
  and ia.username = 'inheritor01'
  and i.account_id = ia.id
  and not exists (select 1
                  from follow f
                  where f.account_id = a.id
                    and f.inheritor_id = i.id);

-- ------------------------------------------------------------
-- 收藏：项目 / 作品 / 资讯各一条
-- ------------------------------------------------------------
insert into favorite (account_id, business_type, business_id)
select a.id, 'PROJECT', p.id
from account a,
     heritage_project p
where a.username = 'user01'
  and p.name = '苏绣'
  and not exists (select 1
                  from favorite f
                  where f.account_id = a.id
                    and f.business_type = 'PROJECT'
                    and f.business_id = p.id);

insert into favorite (account_id, business_type, business_id)
select a.id, 'WORK', w.id
from account a,
     work w
where a.username = 'user01'
  and w.title = '双面绣·猫'
  and not exists (select 1
                  from favorite f
                  where f.account_id = a.id
                    and f.business_type = 'WORK'
                    and f.business_id = w.id);

insert into favorite (account_id, business_type, business_id)
select a.id, 'ARTICLE', t.id
from account a,
     article t
where a.username = 'user01'
  and t.title = '苏绣入选国家级非遗代表性项目名录'
  and not exists (select 1
                  from favorite f
                  where f.account_id = a.id
                    and f.business_type = 'ARTICLE'
                    and f.business_id = t.id);

-- ------------------------------------------------------------
-- 评论：两条正常 + 一条已判违规
-- ------------------------------------------------------------
insert into comment (account_id, business_type, business_id, content, created_at)
select a.id, 'PROJECT', p.id, '在苏州看过一次双面绣，正反两面颜色不同，针脚真的看不见。', now() - interval '2 days'
from account a,
     heritage_project p
where a.username = 'user01'
  and p.name = '苏绣'
  and not exists (select 1
                  from comment c
                  where c.account_id = a.id
                    and c.business_type = 'PROJECT'
                    and c.business_id = p.id);

insert into comment (account_id, business_type, business_id, content, created_at)
select a.id, 'PROJECT', p.id, '平针起落要藏在线里，初学者最容易在收针处露头，建议先练素色小片。', now() - interval '1 day'
from account a,
     heritage_project p
where a.username = 'inheritor02'
  and p.name = '苏绣'
  and not exists (select 1
                  from comment c
                  where c.account_id = a.id
                    and c.business_type = 'PROJECT'
                    and c.business_id = p.id);

insert into comment (account_id, business_type, business_id, content, violation, violation_reason,
                     violated_by, violated_at, created_at)
select a.id, 'PROJECT', p.id, '想学刺绣的加我微信，一对一教学，价格便宜。', true, '演示数据：评论含站外联系方式',
       ad.id, now(), now() - interval '3 hours'
from account a,
     account ad,
     heritage_project p
where a.username = 'inheritor03'
  and ad.username = 'admin'
  and p.name = '苏绣'
  and not exists (select 1
                  from comment c
                  where c.account_id = a.id
                    and c.business_type = 'PROJECT'
                    and c.business_id = p.id);

-- ------------------------------------------------------------
-- 浏览记录：三个对象，最近浏览的排在前面
-- ------------------------------------------------------------
insert into browse_history (account_id, business_type, business_id, created_at, updated_at)
select a.id, 'PROJECT', p.id, now() - interval '5 days', now() - interval '1 hour'
from account a,
     heritage_project p
where a.username = 'user01'
  and p.name = '苏绣'
  and not exists (select 1
                  from browse_history b
                  where b.account_id = a.id
                    and b.business_type = 'PROJECT'
                    and b.business_id = p.id);

insert into browse_history (account_id, business_type, business_id, created_at, updated_at)
select a.id, 'PROJECT', p.id, now() - interval '4 days', now() - interval '2 hours'
from account a,
     heritage_project p
where a.username = 'user01'
  and p.name = '昆曲'
  and not exists (select 1
                  from browse_history b
                  where b.account_id = a.id
                    and b.business_type = 'PROJECT'
                    and b.business_id = p.id);

insert into browse_history (account_id, business_type, business_id, created_at, updated_at)
select a.id, 'WORK', w.id, now() - interval '2 days', now() - interval '30 minutes'
from account a,
     work w
where a.username = 'user01'
  and w.title = '双面绣·猫'
  and not exists (select 1
                  from browse_history b
                  where b.account_id = a.id
                    and b.business_type = 'WORK'
                    and b.business_id = w.id);
