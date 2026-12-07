-- ============================================================
-- V1 · 账号与鉴权
-- 只建地基需要的 5 张表；业务表随各自模块的迁移脚本追加。
-- 命名规则：uk_/idx_/fk_/ck_ 前缀，见 .codex/开发规范/01-架构与分层.md §4
-- ============================================================

-- ------------------------------------------------------------
-- 统一账号表：角色只有一个事实来源，档案表只存资料
-- ------------------------------------------------------------
create table account
(
    id            bigserial primary key,
    username      varchar(50)  not null,
    password_hash varchar(100) not null,
    role          varchar(20)  not null,
    status        varchar(20)  not null default 'ENABLED',
    last_login_at timestamptz,
    created_at    timestamptz  not null default now(),
    updated_at    timestamptz  not null default now(),
    constraint uk_account_username unique (username),
    constraint ck_account_role check (role in ('USER', 'INHERITOR', 'ADMIN')),
    constraint ck_account_status check (status in ('ENABLED', 'DISABLED'))
);

comment on table account is '统一账号表，三种角色共用；禁用只改 status，不删记录';
comment on column account.password_hash is 'BCrypt 哈希，禁止任何形式的明文或可逆存储';

-- ------------------------------------------------------------
-- 普通用户资料
-- ------------------------------------------------------------
create table user_profile
(
    id          bigserial primary key,
    account_id  bigint       not null,
    nickname    varchar(50),
    avatar      varchar(255),
    phone       varchar(20),
    email       varchar(100),
    gender      varchar(10),
    region_code varchar(20),
    created_at  timestamptz  not null default now(),
    updated_at  timestamptz  not null default now(),
    constraint uk_user_profile_account unique (account_id),
    constraint fk_user_profile_account foreign key (account_id) references account (id) on delete cascade,
    constraint ck_user_profile_gender check (gender in ('MALE', 'FEMALE', 'UNKNOWN'))
);

comment on table user_profile is '普通用户资料，与 account 一对一';

-- ------------------------------------------------------------
-- 传承人档案：含审核状态机
-- ------------------------------------------------------------
create table inheritor_profile
(
    id             bigserial primary key,
    account_id     bigint       not null,
    real_name      varchar(50)  not null,
    gender         varchar(10),
    birth_date     date,
    region_code    varchar(20),
    practice_years integer,
    bio            text,
    honors         text,
    style_school   varchar(50),
    avatar         varchar(255),
    audit_status   varchar(20)  not null default 'PENDING',
    reviewer_id    bigint,
    reviewed_at    timestamptz,
    review_comment varchar(500),
    created_at     timestamptz  not null default now(),
    updated_at     timestamptz  not null default now(),
    constraint uk_inheritor_profile_account unique (account_id),
    constraint fk_inheritor_profile_account foreign key (account_id) references account (id) on delete cascade,
    constraint fk_inheritor_profile_reviewer foreign key (reviewer_id) references account (id),
    constraint ck_inheritor_audit_status check (audit_status in ('PENDING', 'PASSED', 'REJECTED')),
    constraint ck_inheritor_gender check (gender in ('MALE', 'FEMALE', 'UNKNOWN')),
    constraint ck_inheritor_years check (practice_years is null or practice_years >= 0)
);

comment on table inheritor_profile is '传承人档案；audit_status 为 PENDING 时不在前台展示';
comment on column inheritor_profile.reviewer_id is '审核人账号 ID，驳回时 review_comment 必填（应用层校验）';

-- 审核队列按状态扫描，列表页按状态 + 时间排序
create index idx_inheritor_audit_status on inheritor_profile (audit_status, created_at desc);

-- ------------------------------------------------------------
-- 传承人领域标签（多项，如 苏绣 / 缂丝）
-- ------------------------------------------------------------
create table inheritor_field
(
    id           bigserial primary key,
    inheritor_id bigint      not null,
    field_code   varchar(30) not null,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now(),
    constraint uk_inheritor_field unique (inheritor_id, field_code),
    constraint fk_inheritor_field_profile foreign key (inheritor_id) references inheritor_profile (id) on delete cascade
);

comment on table inheritor_field is '传承人领域标签，值为字典码，不存中文';

create index idx_inheritor_field_code on inheritor_field (field_code);

-- ------------------------------------------------------------
-- 刷新令牌：只存哈希，支持轮换与吊销
-- ------------------------------------------------------------
create table account_token
(
    id          bigserial primary key,
    account_id  bigint       not null,
    token_hash  varchar(64)  not null,
    issued_at   timestamptz  not null default now(),
    expires_at  timestamptz  not null,
    revoked_at  timestamptz,
    replaced_by bigint,
    user_agent  varchar(300),
    ip          varchar(45),
    created_at  timestamptz  not null default now(),
    updated_at  timestamptz  not null default now(),
    constraint uk_account_token_hash unique (token_hash),
    constraint fk_account_token_account foreign key (account_id) references account (id) on delete cascade,
    constraint fk_account_token_replaced foreign key (replaced_by) references account_token (id)
);

comment on table account_token is 'refresh token 记录，存 sha256 哈希；轮换时旧记录置 revoked_at 并指向新记录';
comment on column account_token.replaced_by is '轮换后的新记录 ID；旧 token 被再次使用即判定重放，吊销该账号全部令牌';

create index idx_account_token_account on account_token (account_id, expires_at desc);
