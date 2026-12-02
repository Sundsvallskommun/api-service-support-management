create table if not exists note_category (
    id              varchar(255) not null,
    name            varchar(255) not null,
    display_name    varchar(255),
    sort_order      integer,
    deprecated      bit          not null default 0,
    municipality_id varchar(8)   not null,
    namespace       varchar(32)  not null,
    created         datetime(6),
    modified        datetime(6),
    primary key (id),
    constraint uq_note_category_namespace_municipality_id_name
        unique (namespace, municipality_id, name)
) engine=InnoDB;

create index if not exists idx_note_category_namespace_municipality_id
    on note_category (namespace, municipality_id);
