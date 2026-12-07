-- ============================================================
-- V13 · 互动（收藏 / 关注 / 评论 / 浏览记录）
--
-- 四张表共用一个设计：account 侧是强外键，业务侧是 (business_type, business_id) 组合。
-- business_id 不加外键 —— 它指向 6 张不同的表（项目/传承人/作品/资讯/活动/商品），
-- 关系库没法表达"多态外键"；用 check 约束把 business_type 的取值钉死，
-- 目标是否还存在由应用层（InteractionTargetResolver）在写入时校验。
--
-- 另外两点也在库里兜底：
--   1) 同一个账号对同一对象只能收藏/关注/浏览一次，靠唯一键；
--   2) 评论只做一级，parent_id / root_id 保留给以后，业务层强制写 null。
-- ============================================================

create table favorite
(
    id            bigserial primary key,
    account_id    bigint      not null,
    business_type varchar(20) not null,
    business_id   bigint      not null,
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now(),
    constraint fk_favorite_account foreign key (account_id) references account (id),
    constraint uk_favorite unique (account_id, business_type, business_id),
    constraint ck_favorite_type check (business_type in
                                       ('PROJECT', 'INHERITOR', 'WORK', 'ARTICLE', 'ACTIVITY', 'PRODUCT'))
);

comment on table favorite is '收藏：商品也允许收藏，相当于心愿单';
comment on column favorite.business_id is '目标对象 ID，多态指向不同业务表，因此不设外键';

-- 详情页要显示"被收藏 N 次"，反查走这个索引
create index idx_favorite_target on favorite (business_type, business_id);

-- ------------------------------------------------------------

create table follow
(
    id           bigserial primary key,
    account_id   bigint      not null,
    inheritor_id bigint      not null,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now(),
    constraint fk_follow_account foreign key (account_id) references account (id),
    -- 传承人档案被删时关注关系跟着消失，避免留下指向空档案的粉丝数
    constraint fk_follow_inheritor foreign key (inheritor_id) references inheritor_profile (id) on delete cascade,
    constraint uk_follow unique (account_id, inheritor_id)
);

comment on table follow is '关注传承人：与"收藏"分开建表，因为关注有唯一业务对象，可以用真外键';

create index idx_follow_inheritor on follow (inheritor_id);

-- ------------------------------------------------------------

create table comment
(
    id               bigserial primary key,
    account_id       bigint      not null,
    business_type    varchar(20) not null,
    business_id      bigint      not null,
    parent_id        bigint,
    root_id          bigint,
    content          varchar(500) not null,
    violation        boolean      not null default false,
    violation_reason varchar(200),
    violated_by      bigint,
    violated_at      timestamptz,
    created_at       timestamptz  not null default now(),
    updated_at       timestamptz  not null default now(),
    constraint fk_comment_account foreign key (account_id) references account (id),
    -- 父评论被删时子评论整棵消失：一级评论违规删除后不该留下孤儿回复
    constraint fk_comment_parent foreign key (parent_id) references comment (id) on delete cascade,
    constraint fk_comment_root foreign key (root_id) references comment (id) on delete cascade,
    constraint ck_comment_type check (business_type in
                                      ('PROJECT', 'INHERITOR', 'WORK', 'ARTICLE', 'ACTIVITY')),
    -- 只有空白字符的评论没有意义，在库里也拦一道
    constraint ck_comment_content check (length(btrim(content)) > 0)
);

comment on table comment is '评论：本期只做一级，parent_id/root_id 留给二级回复';
comment on column comment.business_type is '商品不在可评论范围：评价已从商城去掉，开放商品评论等于把它偷偷加回来';
comment on column comment.violation is '违规标记：置 true 后前台列表整条过滤，作者本人仍能在"我的评论"里看到';

-- 前台评论列表的固定排序：按时间倒序，只取未违规
create index idx_comment_public on comment (business_type, business_id, violation, id desc);
create index idx_comment_account on comment (account_id, id desc);
-- 后台按违规状态筛
create index idx_comment_admin on comment (violation, id desc);

-- ------------------------------------------------------------

create table browse_history
(
    id            bigserial primary key,
    account_id    bigint      not null,
    business_type varchar(20) not null,
    business_id   bigint      not null,
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now(),
    constraint fk_browse_account foreign key (account_id) references account (id),
    -- 唯一键让"重复浏览"变成更新 viewed_at，而不是无限插入新行
    constraint uk_browse unique (account_id, business_type, business_id),
    constraint ck_browse_type check (business_type in
                                     ('PROJECT', 'INHERITOR', 'WORK', 'ARTICLE', 'ACTIVITY', 'PRODUCT'))
);

comment on table browse_history is '浏览记录：同一对象只留一条，updated_at 即最近浏览时间';
comment on column browse_history.updated_at is '最近一次浏览时间；created_at 是首次浏览时间';

create index idx_browse_account on browse_history (account_id, updated_at desc);
