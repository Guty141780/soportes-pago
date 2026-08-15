-- public.administradores definition
-- Drop table
-- DROP TABLE public.administradores;

create table public.administradores ( id bigserial not null,
usuario varchar(100) not null,
password_hash varchar(255) not null,
estado varchar(20) default 'ACTIVO'::character varying not null,
created_at timestamp default CURRENT_TIMESTAMP not null,
updated_at timestamp default CURRENT_TIMESTAMP not null,
constraint administradores_pkey primary key (id),
constraint ck_administrador_estado check (((estado)::text = any ((array['ACTIVO'::character varying,
'INACTIVO'::character varying])::text[]))),
constraint uk_administrador_usuario unique (usuario));
-- Permissions

alter table public.administradores owner to soportes_app;

grant all on
table public.administradores to soportes_app;
