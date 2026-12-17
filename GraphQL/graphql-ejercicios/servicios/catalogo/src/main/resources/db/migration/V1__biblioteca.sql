-- Cambios de esquema versionados por Flyway.
create table autor (
    id varchar(40) primary key,
    nombre varchar(100) not null
);

create table libro (
    id varchar(40) primary key,
    isbn varchar(20) not null unique,
    titulo varchar(120) not null,
    sinopsis varchar(500),
    genero varchar(25) not null check (genero in ('TECNOLOGIA', 'FICCION')),
    publicado date not null,
    autor_id varchar(40) not null references autor(id),
    version integer not null default 0 check (version >= 0)
);

create index libro_genero_id_idx on libro(genero, id);

insert into autor(id, nombre) values ('a-01', 'Ada Salas'), ('a-02', 'Luis Rivera');
insert into libro(id, isbn, titulo, sinopsis, genero, publicado, autor_id, version) values
    ('l-01', '9780000000001', 'GraphQL práctico', 'Contratos y resolvers', 'TECNOLOGIA', '2025-04-03', 'a-01', 0),
    ('l-02', '9780000000002', 'La ciudad de papel', null, 'FICCION', '2024-06-10', 'a-02', 0),
    ('l-03', '9780000000003', 'Servicios componibles', 'Arquitectura distribuida', 'TECNOLOGIA', '2026-01-15', 'a-01', 0);
