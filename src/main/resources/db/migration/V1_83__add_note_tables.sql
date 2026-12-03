create table if not exists note (
    id              varchar(255) not null,
    errand_id       varchar(255) not null,
    municipality_id varchar(8)   not null,
    namespace       varchar(32)  not null,
    role            varchar(255) not null,
    party_id        varchar(255),
    subject         varchar(255) not null,
    body            longtext     not null,
    category        varchar(255),
    created         datetime(6),
    created_by      varchar(255),
    modified        datetime(6),
    modified_by     varchar(255),
    version         bigint default 0 not null,
    primary key (id),
    constraint fk_note_errand_id
        foreign key (errand_id) references errand (id)
        on delete cascade
) engine=InnoDB;

create index if not exists idx_note_errand_id
    on note (errand_id);

create index if not exists idx_note_municipality_id_namespace
    on note (municipality_id, namespace);

create table if not exists note_participant (
    note_id           varchar(255) not null,
    participant_order integer      default 0 not null,
    name              varchar(255) not null,
    organization_name varchar(255),
    external_id_type  varchar(128),
    external_id       varchar(255),
    role              varchar(255),
    primary key (note_id, participant_order),
    constraint fk_note_participant_note_id
        foreign key (note_id) references note (id)
        on delete cascade
) engine=InnoDB;
