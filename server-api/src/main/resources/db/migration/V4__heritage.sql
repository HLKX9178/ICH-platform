-- ============================================================
-- V4 · 非遗内容：分类 / 项目 / 媒体 / 项目-传承人关联
-- 项目与分类之间只存 ID，不建 JPA 关联：列表页用一次 IN 查询批量补名字，
-- 比 ManyToOne 更可控，也不会出现 N+1
-- ============================================================

create table heritage_category
(
    id          bigserial primary key,
    name        varchar(50)  not null,
    icon        varchar(255),
    sort_order  integer      not null default 0,
    status      varchar(20)  not null default 'ENABLED',
    description varchar(500),
    created_at  timestamptz  not null default now(),
    updated_at  timestamptz  not null default now(),
    constraint uk_heritage_category_name unique (name),
    constraint ck_heritage_category_status check (status in ('ENABLED', 'DISABLED'))
);

comment on table heritage_category is '非遗门类（如 传统技艺、传统音乐）；停用后前台不再展示，但历史项目仍可保留';

create index idx_heritage_category_sort on heritage_category (status, sort_order);

-- ------------------------------------------------------------

create table heritage_project
(
    id             bigserial primary key,
    category_id    bigint       not null,
    name           varchar(100) not null,
    level          varchar(20)  not null,
    region_code    varchar(20),
    cover          varchar(255),
    summary        varchar(500),
    content        text,
    view_count     integer      not null default 0,
    publish_status varchar(20)  not null default 'DRAFT',
    origin_lng     numeric(10, 6),
    origin_lat     numeric(10, 6),
    origin_era     varchar(50),
    created_by     bigint,
    created_at     timestamptz  not null default now(),
    updated_at     timestamptz  not null default now(),
    constraint fk_heritage_project_category foreign key (category_id) references heritage_category (id),
    constraint fk_heritage_project_creator foreign key (created_by) references account (id),
    constraint ck_heritage_project_level check (level in ('NATIONAL', 'PROVINCIAL', 'MUNICIPAL', 'COUNTY')),
    constraint ck_heritage_project_publish check (publish_status in ('DRAFT', 'PUBLISHED', 'OFFLINE')),
    constraint ck_heritage_project_view check (view_count >= 0)
);

comment on table heritage_project is '非遗项目主表；DRAFT 与 OFFLINE 都不在前台出现，只有 PUBLISHED 可见';
comment on column heritage_project.origin_lng is '起源地经度，GCJ-02 坐标系，与腾讯地图一致';
comment on column heritage_project.origin_lat is '起源地纬度，GCJ-02 坐标系';

create index idx_heritage_project_category on heritage_project (category_id, publish_status);
create index idx_heritage_project_publish on heritage_project (publish_status, created_at desc);

-- ------------------------------------------------------------

create table heritage_media
(
    id         bigserial primary key,
    project_id bigint       not null,
    media_type varchar(20)  not null,
    url        varchar(500) not null,
    title      varchar(100),
    sort_order integer      not null default 0,
    created_at timestamptz  not null default now(),
    updated_at timestamptz  not null default now(),
    constraint fk_heritage_media_project foreign key (project_id) references heritage_project (id) on delete cascade,
    constraint ck_heritage_media_type check (media_type in ('IMAGE', 'VIDEO', 'AUDIO'))
);

comment on table heritage_media is '项目的图片/视频/音频；整组替换保存，不做逐条增删';

create index idx_heritage_media_project on heritage_media (project_id, sort_order);

-- ------------------------------------------------------------

create table project_inheritor
(
    id           bigserial primary key,
    project_id   bigint      not null,
    inheritor_id bigint      not null,
    sort_order   integer     not null default 0,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now(),
    constraint uk_project_inheritor unique (project_id, inheritor_id),
    constraint fk_project_inheritor_project foreign key (project_id) references heritage_project (id) on delete cascade,
    constraint fk_project_inheritor_inheritor foreign key (inheritor_id) references inheritor_profile (id) on delete cascade
);

comment on table project_inheritor is '项目 ↔ 传承人多对多；用显式中间表而非 @ManyToMany，便于将来加排序与角色';
-- 按传承人查"他参与过哪些项目"是详情页与工作台的高频查询
create index idx_project_inheritor_inheritor on project_inheritor (inheritor_id);
