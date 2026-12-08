create table if not exists note_attachment (
    note_id       varchar(255) not null,
    attachment_id varchar(255) not null,
    constraint uq_note_attachment_note_id_attachment_id
        unique (note_id, attachment_id),
    constraint fk_note_attachment_note_id
        foreign key (note_id) references note (id)
        on delete cascade,
    constraint fk_note_attachment_attachment_id
        foreign key (attachment_id) references attachment (id)
        on delete cascade
) engine=InnoDB;

create index if not exists idx_note_attachment_note_id
    on note_attachment (note_id);

create index if not exists idx_note_attachment_attachment_id
    on note_attachment (attachment_id);
