create table if not exists public.jobs (
                                           id           bigint generated always as identity primary key,
                                           uid          text not null unique,
                                           source       text not null,
                                           title        text not null,
                                           company      text,
                                           url          text,
                                           location     text,
                                           description  text,
                                           published_at text,
                                           score        int,
                                           verdict      text,
                                           summary      text,
                                           notified     boolean not null default false,
                                           created_at   timestamptz not null default now()
    );

create index if not exists jobs_unscored_idx on public.jobs (id desc) where score is null;
create index if not exists jobs_score_idx on public.jobs (score desc);

-- Lock the table: nobody can read or write via the public API keys.
alter table public.jobs enable row level security;
revoke all on public.jobs from anon, authenticated;