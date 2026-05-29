create extension if not exists vector;

create table if not exists travel_order (
    id bigserial primary key,
    order_no varchar(64) not null unique,
    pnr varchar(32) not null,
    passenger_name varchar(128) not null,
    flight_no varchar(32) not null,
    depart_date date not null,
    channel varchar(32) not null,
    order_amount numeric(12, 2) not null,
    paid_amount numeric(12, 2) not null default 0,
    currency varchar(8) not null default 'CNY',
    ticket_status varchar(32) not null,
    order_status varchar(32) not null,
    created_at timestamp not null default now(),
    updated_at timestamp not null default now()
);

create table if not exists payment_txn (
    id bigserial primary key,
    payment_no varchar(64) not null unique,
    order_no varchar(64) not null,
    channel_trade_no varchar(64) not null,
    pay_channel varchar(32) not null,
    amount numeric(12, 2) not null,
    currency varchar(8) not null default 'CNY',
    payment_status varchar(32) not null,
    paid_at timestamp,
    raw_payload jsonb not null default '{}'::jsonb,
    created_at timestamp not null default now()
);

create table if not exists refund_txn (
    id bigserial primary key,
    refund_no varchar(64) not null unique,
    order_no varchar(64) not null,
    payment_no varchar(64),
    channel_refund_no varchar(64),
    refund_amount numeric(12, 2) not null,
    refund_status varchar(32) not null,
    refunded_at timestamp,
    reason varchar(256),
    raw_payload jsonb not null default '{}'::jsonb,
    created_at timestamp not null default now()
);

create table if not exists settlement_record (
    id bigserial primary key,
    settlement_no varchar(64) not null unique,
    channel varchar(32) not null,
    channel_trade_no varchar(64),
    order_no varchar(64),
    gross_amount numeric(12, 2) not null,
    fee_amount numeric(12, 2) not null,
    net_amount numeric(12, 2) not null,
    settlement_date date not null,
    settlement_status varchar(32) not null,
    created_at timestamp not null default now()
);

create table if not exists reconcile_batch (
    id bigserial primary key,
    batch_no varchar(64) not null unique,
    biz_date date not null,
    status varchar(32) not null,
    total_orders int not null default 0,
    total_payments int not null default 0,
    total_refunds int not null default 0,
    total_settlements int not null default 0,
    discrepancy_count int not null default 0,
    started_at timestamp,
    finished_at timestamp,
    created_by varchar(64) not null,
    created_at timestamp not null default now()
);

create table if not exists reconcile_discrepancy (
    id bigserial primary key,
    discrepancy_no varchar(64) not null unique,
    batch_no varchar(64) not null,
    error_type varchar(64) not null,
    severity varchar(16) not null,
    order_no varchar(64),
    payment_no varchar(64),
    refund_no varchar(64),
    settlement_no varchar(64),
    expected_amount numeric(12, 2),
    actual_amount numeric(12, 2),
    diff_amount numeric(12, 2),
    status varchar(32) not null,
    evidence_snapshot jsonb not null default '{}'::jsonb,
    created_at timestamp not null default now(),
    updated_at timestamp not null default now()
);

create table if not exists rule_document (
    id bigserial primary key,
    rule_code varchar(64) not null unique,
    title varchar(256) not null,
    content text not null,
    category varchar(64) not null,
    version varchar(32) not null,
    enabled boolean not null default true,
    created_at timestamp not null default now()
);

create table if not exists rule_chunk (
    id bigserial primary key,
    rule_id bigint not null references rule_document(id),
    chunk_index int not null,
    content text not null,
    embedding vector(1536),
    created_at timestamp not null default now()
);

create table if not exists ai_analysis_record (
    id bigserial primary key,
    discrepancy_no varchar(64) not null,
    request_id varchar(64) not null,
    model_name varchar(128) not null,
    prompt_version varchar(32) not null,
    input_snapshot jsonb not null,
    retrieved_rules jsonb not null default '[]'::jsonb,
    output_json jsonb not null,
    status varchar(32) not null,
    error_message text,
    created_at timestamp not null default now()
);

create table if not exists audit_log (
    id bigserial primary key,
    entity_type varchar(64) not null,
    entity_id varchar(128) not null,
    action varchar(64) not null,
    operator varchar(64) not null,
    before_state jsonb not null default '{}'::jsonb,
    after_state jsonb not null default '{}'::jsonb,
    remark varchar(512),
    created_at timestamp not null default now()
);

create index if not exists idx_payment_order_no on payment_txn(order_no);
create index if not exists idx_payment_channel_trade_no on payment_txn(channel_trade_no);
create index if not exists idx_refund_order_no on refund_txn(order_no);
create index if not exists idx_settlement_order_no on settlement_record(order_no);
create index if not exists idx_discrepancy_batch_no on reconcile_discrepancy(batch_no);
create index if not exists idx_discrepancy_status on reconcile_discrepancy(status);

