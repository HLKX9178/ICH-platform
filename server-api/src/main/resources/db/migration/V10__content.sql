-- ============================================================
-- V10 · 资讯与活动
-- 1) article：资讯文章，走发布状态（草稿 / 发布 / 下架），不是审核
-- 2) activity：传承人发起的线下体验活动，走审核（与作品、商品一致）
-- 3) activity_signup：报名记录，名额靠条件 UPDATE 扣减，防超员
--
-- 三条时间字段的约束都在库里兜底：
--   end_time > start_time、signup_end > signup_start、signup_end <= end_time
-- 应用层仍会再校验一次，因为要给前端可读的提示，而不是一句"违反约束"
-- ============================================================

create table article
(
    id             bigserial primary key,
    title          varchar(150) not null,
    cover          varchar(255),
    summary        varchar(500),
    content        text,
    video_url      varchar(255),
    author         varchar(50),
    source         varchar(100),
    project_id     bigint,
    publish_status varchar(20)  not null default 'DRAFT',
    is_top         boolean      not null default false,
    sort_order     integer      not null default 0,
    view_count     integer      not null default 0,
    created_by     bigint,
    created_at     timestamptz  not null default now(),
    updated_at     timestamptz  not null default now(),
    -- 关联项目被删时文章保留：资讯是独立内容，不该因为项目下架而消失
    constraint fk_article_project foreign key (project_id) references heritage_project (id) on delete set null,
    constraint fk_article_creator foreign key (created_by) references account (id),
    constraint ck_article_status check (publish_status in ('DRAFT', 'PUBLISHED', 'OFFLINE')),
    constraint ck_article_view_count check (view_count >= 0)
);

comment on table article is '非遗资讯：政策动态、项目专题、活动报道';
comment on column article.is_top is '置顶：前台列表优先展示，不参与分页排序';
comment on column article.sort_order is '同置顶状态下的手工排序，越小越靠前';

-- 前台列表的固定排序：置顶 → 手工序 → 最新
create index idx_article_public on article (publish_status, is_top desc, sort_order, id desc);
create index idx_article_project on article (project_id);

-- ------------------------------------------------------------

create table activity
(
    id             bigserial primary key,
    inheritor_id   bigint         not null,
    project_id     bigint,
    title          varchar(150)   not null,
    cover          varchar(255),
    summary        varchar(500),
    content        text,
    location_name  varchar(150),
    address        varchar(255),
    lng            numeric(10, 6),
    lat            numeric(10, 6),
    start_time     timestamptz    not null,
    end_time       timestamptz    not null,
    signup_start   timestamptz    not null,
    signup_end     timestamptz    not null,
    capacity       integer        not null,
    fee            numeric(10, 2) not null default 0,
    contact        varchar(50),
    signup_count   integer        not null default 0,
    audit_status   varchar(20)    not null default 'PENDING',
    reviewer_id    bigint,
    reviewed_at    timestamptz,
    review_comment varchar(500),
    created_at     timestamptz    not null default now(),
    updated_at     timestamptz    not null default now(),
    constraint fk_activity_inheritor foreign key (inheritor_id) references inheritor_profile (id) on delete cascade,
    constraint fk_activity_project foreign key (project_id) references heritage_project (id) on delete set null,
    constraint fk_activity_reviewer foreign key (reviewer_id) references account (id),
    constraint ck_activity_audit check (audit_status in ('PENDING', 'PASSED', 'REJECTED')),
    constraint ck_activity_time check (end_time > start_time),
    constraint ck_activity_signup_window check (signup_end > signup_start),
    -- 报名截止不能晚于活动结束：否则会出现"活动都散了还能报名"
    constraint ck_activity_signup_before_end check (signup_end <= end_time),
    constraint ck_activity_capacity check (capacity > 0),
    constraint ck_activity_fee check (fee >= 0),
    constraint ck_activity_signup_count check (signup_count >= 0)
);

comment on table activity is '非遗体验活动：线上报名、线下签到';
comment on column activity.signup_count is '已占名额，取消报名会回减；与 capacity 的余量决定能否报名';
comment on column activity.lng is 'GCJ-02 坐标，与腾讯地图一致；混入 WGS-84 会偏几百米';

create index idx_activity_public on activity (audit_status, start_time);
create index idx_activity_inheritor on activity (inheritor_id);
create index idx_activity_project on activity (project_id);

-- ------------------------------------------------------------

create table activity_signup
(
    id            bigserial primary key,
    activity_id   bigint      not null,
    account_id    bigint      not null,
    signup_no     varchar(32) not null,
    status        varchar(20) not null default 'SIGNED_UP',
    checked_in_at timestamptz,
    remark        varchar(200),
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now(),
    constraint fk_signup_activity foreign key (activity_id) references activity (id) on delete cascade,
    constraint fk_signup_account foreign key (account_id) references account (id) on delete cascade,
    -- 一活动一人一条：取消后重新报名是改这条记录的状态，不是插新行，
    -- 否则名单里会出现同一个人的多条历史报名
    constraint uk_signup_activity_account unique (activity_id, account_id),
    constraint uk_signup_no unique (signup_no),
    constraint ck_signup_status check (status in ('SIGNED_UP', 'CANCELLED', 'CHECKED_IN'))
);

comment on table activity_signup is '活动报名：唯一键保证一人一活动一条记录，重复报名通过状态切换实现';
comment on column activity_signup.signup_no is '报名号，用于现场核验与证书编号';

create index idx_signup_activity on activity_signup (activity_id, status);
create index idx_signup_account on activity_signup (account_id);
