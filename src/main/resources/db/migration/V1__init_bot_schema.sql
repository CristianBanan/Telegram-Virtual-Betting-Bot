create table telegram_user (
    id bigserial primary key,
    telegram_id bigint not null unique,
    username varchar(120),
    balance numeric(12, 2) not null,
    created_at timestamp not null default current_timestamp
);

create table bot_match_event (
    id bigserial primary key,
    external_id bigint unique,
    league_name varchar(120) not null,
    home_team varchar(120) not null,
    away_team varchar(120) not null,
    start_time timestamp not null,
    status varchar(20) not null,
    result varchar(10),
    source varchar(30) not null,
    home_win_odds numeric(6, 2) not null,
    draw_odds numeric(6, 2) not null,
    away_win_odds numeric(6, 2) not null
);

create table bot_bet (
    id bigserial primary key,
    user_id bigint not null references telegram_user(id),
    match_id bigint not null references bot_match_event(id),
    selection varchar(10) not null,
    odds numeric(6, 2) not null,
    stake numeric(12, 2) not null,
    potential_payout numeric(12, 2) not null,
    status varchar(20) not null,
    placed_at timestamp not null default current_timestamp,
    settled_at timestamp
);

create table bot_state (
    state_key varchar(100) primary key,
    state_value varchar(255) not null
);
