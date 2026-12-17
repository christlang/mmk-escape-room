create table if not exists player (
  id       bigint generated always as identity primary key,
  token    varchar(36) not null unique,
  name     varchar(24) not null,
  name_key varchar(48) not null unique
);
create table if not exists progress (
  player_id bigint  not null references player(id),
  task_id   int     not null,
  wrong     int     not null default 0,
  points    int     not null default 0,
  solved_at bigint,
  primary key (player_id, task_id)
);
