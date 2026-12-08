-- ============================================================
-- V16 · 项目时空卡（时间轴节点）
--
-- 对应技术方案 §13.2。项目详情页的「时空」模块靠这张表：
-- 每个节点带年代标签与自己的坐标，点时间轴时地图飞向该点。
--
-- 与 heritage_project 的 origin_* 是两层数据：
--   origin_* 回答"起源于哪、什么年代"（一个点）；
--   timeline 回答"后来发生过什么、在哪个地点"（多个点）。
-- 因此节点不设"至少一条"约束：没有节点的项目，前端整块隐藏即可。
--
-- 列名用 sort_order 而不是方案里的 sort：与项目内其它表（heritage_media）保持一致。
-- ============================================================

create table project_timeline_event
(
    id          bigserial primary key,
    project_id  bigint       not null,
    era         varchar(50)  not null,
    year_label  varchar(30),
    title       varchar(100) not null,
    description text,
    lng         numeric(10, 6),
    lat         numeric(10, 6),
    image_url   varchar(255),
    sort_order  integer      not null default 0,
    created_at  timestamptz  not null default now(),
    updated_at  timestamptz  not null default now(),
    constraint fk_timeline_project foreign key (project_id) references heritage_project (id) on delete cascade,
    constraint ck_timeline_sort check (sort_order >= 0)
);

comment on table project_timeline_event is '项目时间轴节点；整组覆盖式保存，删除随项目级联';
comment on column project_timeline_event.era is '年代分组，如 宋 / 明 / 近代 / 当代；前端按此做时间轴刻度';
comment on column project_timeline_event.year_label is '展示用年份文案，如「约 1086 年」；允许模糊表述，不存真实日期';
comment on column project_timeline_event.lng is '该节点经度，GCJ-02；为空时前端回落到项目的起源地坐标';

create index idx_timeline_project on project_timeline_event (project_id, sort_order);
