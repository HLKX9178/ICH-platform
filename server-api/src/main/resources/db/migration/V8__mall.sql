-- ============================================================
-- V8 · 文创商城：商品 / 地址 / 购物车 / 订单
-- 设计要点：
--   1) 一个订单只属于一个传承人（按"店铺"拆单），避免一单多商家导致发货状态冲突
--   2) 下单只扣库存，不做预占；条件 UPDATE 保证不超卖
--   3) 订单明细是快照：商品名、单价、封面都存副本，商品改价不影响历史订单
--   4) 金额一律 numeric(10,2)，不用 float/double
-- ============================================================

create table product
(
    id              bigserial primary key,
    inheritor_id    bigint         not null,
    project_id      bigint,
    name            varchar(100)   not null,
    category        varchar(30),
    cover           varchar(255),
    summary         varchar(500),
    description     text,
    craft           varchar(1000),
    meaning         varchar(1000),
    notice          varchar(1000),
    price           numeric(10, 2) not null,
    stock           integer        not null default 0,
    sales           integer        not null default 0,
    on_shelf        boolean        not null default false,
    audit_status    varchar(20)    not null default 'PENDING',
    reviewer_id     bigint,
    reviewed_at     timestamptz,
    review_comment  varchar(500),
    created_at      timestamptz    not null default now(),
    updated_at      timestamptz    not null default now(),
    constraint fk_product_inheritor foreign key (inheritor_id) references inheritor_profile (id) on delete cascade,
    constraint fk_product_project foreign key (project_id) references heritage_project (id) on delete set null,
    constraint fk_product_reviewer foreign key (reviewer_id) references account (id),
    constraint ck_product_price check (price >= 0),
    constraint ck_product_stock check (stock >= 0),
    constraint ck_product_sales check (sales >= 0),
    constraint ck_product_audit check (audit_status in ('PENDING', 'PASSED', 'REJECTED')),
    constraint ck_product_category check (category is null or category in
        ('CRAFT', 'STATIONERY', 'ACCESSORY', 'CLOTHING', 'FOOD', 'OTHER'))
);

comment on table product is '文创商品；前台只展示"已通过审核且已上架"的，两者缺一不可';
comment on column product.craft is '工艺说明，详情页"它是怎么做出来的"';
comment on column product.meaning is '文化寓意，详情页"纹样/造型代表什么"';
comment on column product.sales is '累计销量，仅统计已支付订单，取消订单会回退';

create index idx_product_inheritor on product (inheritor_id, audit_status);
create index idx_product_shelf on product (audit_status, on_shelf, created_at desc);
create index idx_product_category on product (category) where category is not null;
create index idx_product_project on product (project_id) where project_id is not null;

-- ------------------------------------------------------------

create table product_image
(
    id         bigserial primary key,
    product_id bigint       not null,
    url        varchar(500) not null,
    caption    varchar(100),
    sort_order integer      not null default 0,
    created_at timestamptz  not null default now(),
    updated_at timestamptz  not null default now(),
    constraint fk_product_image_product foreign key (product_id) references product (id) on delete cascade
);

create index idx_product_image_product on product_image (product_id, sort_order);

-- ------------------------------------------------------------

create table address
(
    id            bigserial primary key,
    account_id    bigint       not null,
    receiver_name varchar(50)  not null,
    phone         varchar(20)  not null,
    region_code   varchar(20),
    region_text   varchar(100) not null,
    detail        varchar(200) not null,
    is_default    boolean      not null default false,
    created_at    timestamptz  not null default now(),
    updated_at    timestamptz  not null default now(),
    constraint fk_address_account foreign key (account_id) references account (id) on delete cascade
);

comment on table address is '收货地址；每人最多一个默认地址，由部分唯一索引保证';

-- 部分唯一索引：一个账号只能有一条 is_default = true。比在应用层"先清后设"更可靠
create unique index uk_address_default on address (account_id) where is_default;
create index idx_address_account on address (account_id, id desc);

-- ------------------------------------------------------------

create table cart_item
(
    id         bigserial primary key,
    account_id bigint      not null,
    product_id bigint      not null,
    quantity   integer     not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint fk_cart_account foreign key (account_id) references account (id) on delete cascade,
    constraint fk_cart_product foreign key (product_id) references product (id) on delete cascade,
    constraint uk_cart_account_product unique (account_id, product_id),
    constraint ck_cart_quantity check (quantity between 1 and 99)
);

comment on table cart_item is '购物车；同一账号同一商品只保留一条，重复加入时累加数量';

create index idx_cart_account on cart_item (account_id, id desc);

-- ------------------------------------------------------------

create table orders
(
    id               bigserial primary key,
    order_no         varchar(32)    not null,
    account_id       bigint         not null,
    inheritor_id     bigint         not null,
    status           varchar(20)    not null default 'PENDING_PAYMENT',
    total_amount     numeric(10, 2) not null,
    item_count       integer        not null,
    receiver_name    varchar(50)    not null,
    receiver_phone   varchar(20)    not null,
    region_text      varchar(100)   not null,
    receiver_address varchar(200)   not null,
    remark           varchar(200),
    expire_at        timestamptz    not null,
    paid_at          timestamptz,
    shipped_at       timestamptz,
    completed_at     timestamptz,
    cancelled_at     timestamptz,
    cancel_reason    varchar(100),
    tracking_no      varchar(50),
    created_at       timestamptz    not null default now(),
    updated_at       timestamptz    not null default now(),
    constraint uk_orders_no unique (order_no),
    constraint fk_orders_account foreign key (account_id) references account (id),
    constraint fk_orders_inheritor foreign key (inheritor_id) references inheritor_profile (id),
    constraint ck_orders_status check (status in ('PENDING_PAYMENT', 'PAID', 'SHIPPED', 'COMPLETED', 'CANCELLED')),
    constraint ck_orders_amount check (total_amount >= 0),
    constraint ck_orders_item_count check (item_count > 0)
);

comment on table orders is '订单；一个订单只含一位传承人的商品（按店铺拆单）';
comment on column orders.receiver_address is '收货地址快照，地址簿后续修改不影响历史订单';
comment on column orders.expire_at is '支付截止时间，定时任务据此自动取消';

create index idx_orders_account on orders (account_id, status, created_at desc);
create index idx_orders_inheritor on orders (inheritor_id, status, created_at desc);
create index idx_orders_expire on orders (status, expire_at);

-- ------------------------------------------------------------

create table order_item
(
    id            bigserial primary key,
    order_id      bigint         not null,
    product_id    bigint         not null,
    product_name  varchar(100)   not null,
    product_cover varchar(255),
    price         numeric(10, 2) not null,
    quantity      integer        not null,
    subtotal      numeric(10, 2) not null,
    created_at    timestamptz    not null default now(),
    updated_at    timestamptz    not null default now(),
    constraint fk_order_item_order foreign key (order_id) references orders (id) on delete cascade,
    constraint ck_order_item_price check (price >= 0),
    constraint ck_order_item_qty check (quantity > 0),
    constraint ck_order_item_subtotal check (subtotal >= 0)
);

comment on table order_item is '订单明细快照；product_id 不建外键，商品删除也不影响历史订单可读性';

create index idx_order_item_order on order_item (order_id);
create index idx_order_item_product on order_item (product_id);
