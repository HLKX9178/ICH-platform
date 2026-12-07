-- ============================================================
-- V6 · 师承谱系与作品
-- 1) lineage_relation：传承人之间的多师多徒关系，写入时由应用层做环检测
-- 2) work：作品，挂在传承人下，可关联项目；走审核
-- 3) work_image：作品图集，整组替换保存
-- 4) work_hotspot：作品图上的讲解热点，坐标用百分比
--
-- 表之间只存 ID，不建 JPA 关联：列表与详情都是一次 IN 批量补齐，
-- 避免 ManyToOne 默认 EAGER 带来的 N+1
-- ============================================================

create table lineage_relation
(
    id            bigserial primary key,
    master_id     bigint      not null,
    apprentice_id bigint      not null,
    start_year    integer,
    relation_note varchar(500),
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now(),
    constraint fk_lineage_master foreign key (master_id) references inheritor_profile (id) on delete cascade,
    constraint fk_lineage_apprentice foreign key (apprentice_id) references inheritor_profile (id) on delete cascade,
    constraint uk_lineage_pair unique (master_id, apprentice_id),
    -- 自环在数据库层兜底，环检测（A→B→C→A）只能由应用层做，SQL 里写不出递归约束
    constraint ck_lineage_not_self check (master_id <> apprentice_id),
    constraint ck_lineage_start_year check (start_year is null or start_year between 1900 and 2100)
);

comment on table lineage_relation is '师承关系：一个师父可有多个徒弟，一个徒弟也可有多个师父（多师多徒）';
comment on column lineage_relation.start_year is '拜师年份，用于星图连线标注与时间轴排序';

create index idx_lineage_master on lineage_relation (master_id);
create index idx_lineage_apprentice on lineage_relation (apprentice_id);

-- ------------------------------------------------------------

create table work
(
    id                bigserial primary key,
    inheritor_id      bigint       not null,
    project_id        bigint,
    title             varchar(100) not null,
    cover             varchar(255),
    summary           varchar(500),
    description       text,
    is_representative boolean      not null default false,
    audit_status      varchar(20)  not null default 'PENDING',
    reviewer_id       bigint,
    reviewed_at       timestamptz,
    review_comment    varchar(500),
    view_count        integer      not null default 0,
    created_at        timestamptz  not null default now(),
    updated_at        timestamptz  not null default now(),
    constraint fk_work_inheritor foreign key (inheritor_id) references inheritor_profile (id) on delete cascade,
    -- 项目被删时作品保留：作品是传承人的成果，不该因项目下架而消失
    constraint fk_work_project foreign key (project_id) references heritage_project (id) on delete set null,
    constraint fk_work_reviewer foreign key (reviewer_id) references account (id),
    constraint ck_work_audit_status check (audit_status in ('PENDING', 'PASSED', 'REJECTED')),
    constraint ck_work_view_count check (view_count >= 0)
);

comment on table work is '非遗作品；前台只展示 PASSED，作者改稿后退回 PENDING 重新审核';
comment on column work.is_representative is '是否代表作，前台详情页优先展示';

create index idx_work_inheritor on work (inheritor_id, audit_status);
create index idx_work_audit on work (audit_status, created_at desc);
create index idx_work_project on work (project_id) where project_id is not null;

-- ------------------------------------------------------------

create table work_image
(
    id         bigserial primary key,
    work_id    bigint       not null,
    url        varchar(500) not null,
    caption    varchar(100),
    sort_order integer      not null default 0,
    created_at timestamptz  not null default now(),
    updated_at timestamptz  not null default now(),
    constraint fk_work_image_work foreign key (work_id) references work (id) on delete cascade
);

comment on table work_image is '作品图集；顺序即展示顺序，整组替换保存';

create index idx_work_image_work on work_image (work_id, sort_order);

-- ------------------------------------------------------------

create table work_hotspot
(
    id          bigserial primary key,
    work_id     bigint        not null,
    x_percent   numeric(5, 2) not null,
    y_percent   numeric(5, 2) not null,
    title       varchar(50)   not null,
    description varchar(500),
    sort_order  integer       not null default 0,
    created_at  timestamptz   not null default now(),
    updated_at  timestamptz   not null default now(),
    constraint fk_work_hotspot_work foreign key (work_id) references work (id) on delete cascade,
    -- 百分比坐标：换分辨率、换裁切都不用重标，前端按容器宽高换算像素
    constraint ck_work_hotspot_x check (x_percent >= 0 and x_percent <= 100),
    constraint ck_work_hotspot_y check (y_percent >= 0 and y_percent <= 100)
);

comment on table work_hotspot is '作品图上的讲解热点，坐标是相对封面图的百分比（0–100）';
comment on column work_hotspot.x_percent is '水平位置百分比，0 为左边缘';

create index idx_work_hotspot_work on work_hotspot (work_id, sort_order);
