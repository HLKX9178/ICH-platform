-- ============================================================
-- V2 · 演示种子数据（非生产数据）
-- 三个角色各一个账号，密码统一 Admin@123456（BCrypt，cost=10）
-- 其余业务数据随各自模块的迁移脚本补充，不在这里堆
-- ============================================================

insert into account (username, password_hash, role, status)
values ('admin', '$2a$10$jymM2Tt.yJwn6pgB0LkGsewOdzPsfYAKVuvR9kRNfmPDKoeRoq2lu', 'ADMIN', 'ENABLED'),
       ('inheritor01', '$2a$10$jymM2Tt.yJwn6pgB0LkGsewOdzPsfYAKVuvR9kRNfmPDKoeRoq2lu', 'INHERITOR', 'ENABLED'),
       ('user01', '$2a$10$jymM2Tt.yJwn6pgB0LkGsewOdzPsfYAKVuvR9kRNfmPDKoeRoq2lu', 'USER', 'ENABLED')
on conflict (username) do nothing;

-- 普通用户资料
insert into user_profile (account_id, nickname, gender, region_code)
select id, '演示用户', 'UNKNOWN', '330100'
from account
where username = 'user01'
on conflict (account_id) do nothing;

-- 传承人档案：已通过审核，方便前台直接看到内容
insert into inheritor_profile (account_id, real_name, gender, birth_date, region_code,
                               practice_years, bio, style_school, avatar, audit_status, reviewed_at)
select id,
       '陈守拙',
       'MALE',
       date '1968-03-12',
       '330100',
       40,
       '自少年随父学艺，专攻平针与套针，作品以江南水乡题材见长。',
       '苏绣·平针',
       null,
       'PASSED',
       now()
from account
where username = 'inheritor01'
on conflict (account_id) do nothing;

-- 领域标签（字典码，中文在前端字典表里）
insert into inheritor_field (inheritor_id, field_code)
select p.id, 'EMBROIDERY'
from inheritor_profile p
         join account a on a.id = p.account_id
where a.username = 'inheritor01'
on conflict (inheritor_id, field_code) do nothing;
