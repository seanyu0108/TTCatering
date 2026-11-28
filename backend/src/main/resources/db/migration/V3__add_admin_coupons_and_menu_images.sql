alter table menu_items
    add column image_url varchar(255) not null default '';

update menu_items
set image_url = '/static/menu/' || id || '.jpg';

create table admin_users (
    username varchar(60) primary key,
    password_hash varchar(255) not null,
    display_name varchar(80) not null,
    active boolean not null default true,
    created_at timestamptz not null default now()
);

create table coupons (
    id uuid primary key,
    title varchar(80) not null,
    description varchar(180) not null default '',
    discount_type varchar(16) not null check (discount_type in ('FIXED', 'PERCENT')),
    discount_value int not null check (discount_value > 0),
    max_discount_fen int check (max_discount_fen is null or max_discount_fen > 0),
    minimum_fen int not null default 0 check (minimum_fen >= 0),
    total_quantity int check (total_quantity is null or total_quantity > 0),
    starts_at timestamptz not null,
    ends_at timestamptz not null,
    active boolean not null default true,
    created_at timestamptz not null default now(),
    check (ends_at > starts_at)
);

create table coupon_claims (
    id uuid primary key,
    coupon_id uuid not null references coupons(id) on delete cascade,
    customer_key varchar(80) not null,
    claimed_at timestamptz not null default now(),
    used_at timestamptz,
    used_order_id uuid,
    unique (coupon_id, customer_key)
);

create index idx_coupon_claims_customer on coupon_claims(customer_key, used_at);

alter table customer_orders
    add column original_fen int,
    add column discount_fen int not null default 0,
    add column coupon_claim_id uuid references coupon_claims(id),
    add column coupon_title varchar(80) not null default '';

update customer_orders set original_fen = total_fen;
alter table customer_orders alter column original_fen set not null;

alter table coupon_claims
    add constraint fk_coupon_claims_used_order
        foreign key (used_order_id) references customer_orders(id);

create index idx_customer_orders_coupon_claim on customer_orders(coupon_claim_id);

insert into coupons (
    id, title, description, discount_type, discount_value, max_discount_fen, minimum_fen,
    total_quantity, starts_at, ends_at, active
) values
(
    '6b8d3d35-69a8-4c9d-91ca-93b7f2aa1a01',
    '新客立减 5 元',
    '到店点餐满 30 元可用，每位顾客限领一次。',
    'FIXED',
    500,
    null,
    3000,
    500,
    now() - interval '1 day',
    now() + interval '365 days',
    true
),
(
    '6b8d3d35-69a8-4c9d-91ca-93b7f2aa1a02',
    '冬日九折券',
    '订单满 20 元可用，最高优惠 8 元。',
    'PERCENT',
    10,
    800,
    2000,
    1000,
    now() - interval '1 day',
    now() + interval '365 days',
    true
);
