-- ============================================================
-- V11 · 资讯与活动演示数据
-- 时间都用 now() ± interval 生成，保证任何时候迁移完都能演示：
-- 一个"报名中"的活动、一个"待审核"的活动、一个"已结束"的活动
-- 全部带 not exists 守卫，可重复执行
-- ============================================================

insert into article (title, cover, summary, content, author, source, project_id, publish_status, is_top, sort_order)
select '苏绣入选国家级非遗代表性项目名录',
       '/files/demo/article-suxiu.jpg',
       '苏绣以"平、齐、细、密、匀、顺、和、光"八字著称，本次入选的是苏州刺绣研究所申报的传统美术类项目。',
       '<p>苏绣发源于苏州吴县一带，至今已有两千余年历史。宋代已具相当规模，明清时期形成"家家养蚕、户户刺绣"的局面。</p><p>本次入选项目以传统针法体系为核心，涵盖平针、套针、乱针、打籽等 40 余种针法。</p>',
       '非遗编辑部',
       '苏州市文化广电和旅游局',
       1, 'PUBLISHED', true, 0
where not exists (select 1 from article where title = '苏绣入选国家级非遗代表性项目名录');

insert into article (title, cover, summary, content, author, source, project_id, publish_status, is_top, sort_order)
select '昆曲进校园：六百年的水磨腔如何被年轻人接住',
       '/files/demo/article-kunqu.jpg',
       '一所中学把昆曲社团做成了必修选修课，三年下来，能完整唱下《游园惊梦》的学生有 37 人。',
       '<p>昆曲被称为"百戏之祖"，2001 年被联合国教科文组织列为首批"人类口头和非物质遗产代表作"。</p><p>校园传承的难点不在兴趣，而在师资与课时。本文记录了一所中学的三年实践。</p>',
       '非遗编辑部',
       '中国非物质文化遗产网',
       2, 'PUBLISHED', false, 10
where not exists (select 1 from article where title = '昆曲进校园：六百年的水磨腔如何被年轻人接住');

insert into article (title, cover, summary, content, author, source, project_id, publish_status, is_top, sort_order)
select '龙泉青瓷：火与土的一千年（草稿）',
       null,
       '待补充：龙泉窑的兴衰脉络与当代复烧。',
       '<p>草稿内容，用于验证前台不可见。</p>',
       '非遗编辑部',
       null,
       3, 'DRAFT', false, 20
where not exists (select 1 from article where title = '龙泉青瓷：火与土的一千年（草稿）');

-- ------------------------------------------------------------

insert into activity (inheritor_id, project_id, title, cover, summary, content,
                      location_name, address, lng, lat,
                      start_time, end_time, signup_start, signup_end,
                      capacity, fee, contact, signup_count, audit_status,
                      reviewer_id, reviewed_at, review_comment)
select 1, 1, '苏绣双面绣体验课 · 平江路',
       '/files/demo/activity-suxiu.jpg',
       '两小时 hands-on：从劈线到落针，带走一件自己绣的团扇扇面。',
       '<p>适合零基础。现场提供绷架、真丝面料与 12 色蚕丝线，成品可带走。</p>',
       '平江路非遗工坊',
       '江苏省苏州市姑苏区平江路 88 号',
       120.632, 31.317,
       now() + interval '10 days', now() + interval '10 days 3 hours',
       now() - interval '1 day', now() + interval '7 days',
       20, 128.00, '0512-88886666', 1, 'PASSED',
       1, now() - interval '2 days', '课程说明完整，同意发布'
where not exists (select 1 from activity where title = '苏绣双面绣体验课 · 平江路');

insert into activity (inheritor_id, project_id, title, cover, summary, content,
                      location_name, address, lng, lat,
                      start_time, end_time, signup_start, signup_end,
                      capacity, fee, contact, signup_count, audit_status)
select 4, 3, '龙泉青瓷拉坯体验 · 陶艺工坊',
       '/files/demo/activity-celadon.jpg',
       '从揉泥到拉坯，体验一次"手随泥走"的过程。',
       '<p>含 1 公斤瓷土与修坯工具，烧制需 15 天，可邮寄。</p>',
       '青禾陶艺工坊',
       '浙江省龙泉市剑池路 12 号',
       119.141, 28.074,
       now() + interval '20 days', now() + interval '20 days 2 hours',
       now(), now() + interval '15 days',
       12, 268.00, '0578-66668888', 0, 'PENDING'
where not exists (select 1 from activity where title = '龙泉青瓷拉坯体验 · 陶艺工坊');

insert into activity (inheritor_id, project_id, title, cover, summary, content,
                      location_name, address, lng, lat,
                      start_time, end_time, signup_start, signup_end,
                      capacity, fee, contact, signup_count, audit_status,
                      reviewer_id, reviewed_at, review_comment)
select 1, 1, '苏绣藏品鉴赏（已结束）',
       '/files/demo/activity-gallery.jpg',
       '上一期活动，用于验证"已结束"筛选与报名窗口关闭。',
       '<p>已结束的活动仍可在前台查看，但不可报名。</p>',
       '苏州刺绣研究所展厅',
       '江苏省苏州市姑苏区景德路 274 号',
       120.618, 31.311,
       now() - interval '10 days', now() - interval '10 days' + interval '2 hours',
       now() - interval '30 days', now() - interval '15 days',
       15, 0.00, '0512-88886666', 0, 'PASSED',
       1, now() - interval '32 days', '公益场次，同意发布'
where not exists (select 1 from activity where title = '苏绣藏品鉴赏（已结束）');

-- ------------------------------------------------------------

insert into activity_signup (activity_id, account_id, signup_no, status, remark)
select a.id, acc.id, 'SU20261207000001', 'SIGNED_UP', '希望安排靠窗位置'
from activity a, account acc
where a.title = '苏绣双面绣体验课 · 平江路' and acc.username = 'user01'
  and not exists (select 1 from activity_signup s where s.activity_id = a.id and s.account_id = acc.id);
