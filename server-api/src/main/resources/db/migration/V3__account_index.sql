-- ============================================================
-- V3 · 账号列表查询支撑
-- 管理员列表按「角色 + 状态」筛选并按创建时间倒序，单列索引帮不上忙
-- ============================================================

create index idx_account_role_status on account (role, status, created_at desc);

comment on index idx_account_role_status is '后台账号列表：角色筛选 + 状态筛选 + 创建时间倒序';
