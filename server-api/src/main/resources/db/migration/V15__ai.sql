-- ============================================================
-- V15 · AI（会话 / 消息 / 知识切片）
--
-- pgvector 扩展在这里开：Compose 用的就是 pgvector/pgvector:pg16 镜像，
-- 但扩展默认没装。create extension 幂等，重复执行无副作用。
--
-- ai_chunk 是全库唯一带向量列的表：
--   - embedding 用 1024 维（bge-m3 的输出维度），列上加 HNSW 余弦索引；
--   - source_id 是多态（指向项目/传承人/作品/资讯/活动/商品），因此不设外键，
--     来源删除后的孤儿块由重建任务清理，不做级联；
--   - (source_type, source_id, chunk_index) 唯一，保证重建时可以整段替换而不重复。
-- ============================================================

create extension if not exists vector;

-- ------------------------------------------------------------

create table ai_session
(
    id              bigserial primary key,
    account_id      bigint,
    title           varchar(100),
    last_message_at timestamptz not null default now(),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    -- 游客也能用「拍图识非遗」，这类会话没有账号，account_id 可空
    constraint fk_ai_session_account foreign key (account_id) references account (id) on delete cascade
);

comment on table ai_session is 'AI 会话：一个话题一条，标题取首条提问的前 30 字';
comment on column ai_session.account_id is '游客会话为空；登录用户的历史会话靠它过滤';

create index idx_ai_session_account on ai_session (account_id, last_message_at desc);

-- ------------------------------------------------------------

create table ai_message
(
    id          bigserial primary key,
    session_id  bigint      not null,
    role        varchar(20) not null,
    content     text,
    images      jsonb,
    sources     jsonb,
    tool_trace  jsonb,
    token_count integer     not null default 0,
    created_at  timestamptz not null default now(),
    updated_at  timestamptz not null default now(),
    constraint fk_ai_message_session foreign key (session_id) references ai_session (id) on delete cascade,
    constraint ck_ai_message_role check (role in ('USER', 'ASSISTANT', 'SYSTEM'))
);

comment on table ai_message is 'AI 消息：一轮问答两条（USER + ASSISTANT）';
comment on column ai_message.images is '用户上传图片的引用列表，不存 base64（体积太大）';
comment on column ai_message.sources is '回答引用的快照 [{type,id,title,chunkId}]，历史回看不查向量库';
comment on column ai_message.tool_trace is '本轮调用过的工具与参数，用于排障与答辩演示';
comment on column ai_message.token_count is '估算 token，用于成本观察；不是精确计费值';

create index idx_ai_message_session on ai_message (session_id, id);

-- ------------------------------------------------------------

create table ai_chunk
(
    id          bigserial primary key,
    source_type varchar(20)  not null,
    source_id   bigint       not null,
    chunk_index integer      not null,
    title       varchar(200),
    content     text         not null,
    embedding   vector(1024) not null,
    metadata    jsonb,
    created_at  timestamptz  not null default now(),
    updated_at  timestamptz  not null default now(),
    constraint uk_ai_chunk unique (source_type, source_id, chunk_index),
    constraint ck_ai_chunk_source check (source_type in
                                         ('PROJECT', 'INHERITOR', 'WORK', 'ARTICLE', 'ACTIVITY', 'PRODUCT'))
);

comment on table ai_chunk is '知识切片：入库时按语义切块并向量化，检索只读这张表';
comment on column ai_chunk.title is '切块时带上的来源标题，检索命中后作为引用展示与 prompt 上下文前缀';
comment on column ai_chunk.metadata is '来源附加信息，如项目级别、地区码、发布时间';

create index idx_ai_chunk_source on ai_chunk (source_type, source_id);

-- HNSW 比 IVFFlat 更适合"数据量不大但要即时可用"的场景：
-- IVFFlat 需要先有足够数据再建索引，HNSW 可以边写边查。
create index idx_ai_chunk_embedding on ai_chunk using hnsw (embedding vector_cosine_ops);
