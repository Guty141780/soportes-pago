-- public.auditoria definition
-- Drop table
-- DROP TABLE public.auditoria;

create table public.auditoria ( id bigserial not null,
id_persona int8 null,
id_administrador int8 null,
id_soporte int8 null,
accion varchar(100) not null,
ip varchar(45) null,
fecha timestamp default CURRENT_TIMESTAMP not null,
detalle text null,
constraint auditoria_pkey primary key (id));

create index idx_auditoria_administrador on
public.auditoria
    using btree (id_administrador);

create index idx_auditoria_fecha on
public.auditoria
    using btree (fecha);

create index idx_auditoria_persona on
public.auditoria
    using btree (id_persona);

create index idx_auditoria_soporte on
public.auditoria
    using btree (id_soporte);
-- Permissions

alter table public.auditoria owner to soportes_app;

grant all on
table public.auditoria to soportes_app;
-- public.auditoria foreign keys

alter table public.auditoria add constraint fk_auditoria_administrador foreign key (id_administrador) references public.administradores(id);

alter table public.auditoria add constraint fk_auditoria_persona foreign key (id_persona) references public.persona(id);

alter table public.auditoria add constraint fk_auditoria_soporte foreign key (id_soporte) references public.soportes(id);
