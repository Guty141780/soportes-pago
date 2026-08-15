-- public.soportes definition
-- Drop table
-- DROP TABLE public.soportes;

create table public.soportes ( id bigserial not null,
id_persona int8 not null,
nombre_archivo varchar(255) not null,
nombre_original varchar(255) not null,
ruta_storage varchar(500) not null,
tipo_archivo varchar(100) not null,
tamano_bytes int8 not null,
estado varchar(20) default 'PENDIENTE'::character varying not null,
motivo_rechazo varchar(500) null,
fecha_subida timestamp default CURRENT_TIMESTAMP not null,
fecha_revision timestamp null,
id_administrador_revision int8 null,
created_at timestamp default CURRENT_TIMESTAMP not null,
updated_at timestamp default CURRENT_TIMESTAMP not null,
valor_abonado numeric(12, 2) not null,
id_boleta int8 null,
constraint ck_soporte_estado check (((estado)::text = any ((array['PENDIENTE'::character varying,
'APROBADO'::character varying,
'RECHAZADO'::character varying])::text[]))),
constraint ck_soporte_motivo_rechazo check (((((estado)::text = 'RECHAZADO'::text)
and (motivo_rechazo is not null))
or ((estado)::text <> 'RECHAZADO'::text))),
constraint ck_soporte_revision check (((((estado)::text = 'PENDIENTE'::text)
and (fecha_revision is null)
and (id_administrador_revision is null))
or (((estado)::text = any ((array['APROBADO'::character varying,
'RECHAZADO'::character varying])::text[]))
and (fecha_revision is not null)
and (id_administrador_revision is not null)))),
constraint ck_soporte_tamano check ((tamano_bytes > 0)),
constraint ck_soporte_valor_abonado check ((valor_abonado > (0)::numeric)),
constraint soportes_pkey primary key (id));

create index idx_soportes_administrador on
public.soportes
    using btree (id_administrador_revision);

create index idx_soportes_estado on
public.soportes
    using btree (estado);

create index idx_soportes_fecha_subida on
public.soportes
    using btree (fecha_subida);

create index idx_soportes_persona on
public.soportes
    using btree (id_persona);
-- Permissions

alter table public.soportes owner to soportes_app;

grant all on
table public.soportes to soportes_app;
-- public.soportes foreign keys

alter table public.soportes add constraint fk_soporte_administrador foreign key (id_administrador_revision) references public.administradores(id);

alter table public.soportes add constraint fk_soporte_persona foreign key (id_persona) references public.persona(id);
