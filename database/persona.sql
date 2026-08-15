-- public.persona definition
-- Drop table
-- DROP TABLE public.persona;

create table public.persona ( id bigserial not null,
nombre varchar(100) not null,
apellido varchar(100) not null,
estado varchar(20) default 'ACTIVO'::character varying not null,
created_at timestamp default CURRENT_TIMESTAMP not null,
updated_at timestamp default CURRENT_TIMESTAMP not null,
numero_celular varchar(20) null,
constraint ck_persona_estado check (((estado)::text = any ((array['ACTIVO'::character varying,
'INACTIVO'::character varying])::text[]))),
constraint persona_pkey primary key (id),
constraint uq_persona_numero_celular unique (numero_celular));
-- Permissions

alter table public.persona owner to soportes_app;

grant all on
table public.persona to soportes_app;
