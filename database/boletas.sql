-- public.boletas definition
-- Unicidad vigente: uk_boletas_numero_valor UNIQUE (numero_boleta, valor_boleta)
-- El mismo numero_boleta puede repetirse si valor_boleta es distinto.

create table public.boletas ( id bigserial not null,
id_persona int8 not null,
numero_boleta varchar(50) not null,
estado varchar(20) not null,
created_at timestamp default CURRENT_TIMESTAMP not null,
updated_at timestamp default CURRENT_TIMESTAMP not null,
valor_boleta numeric(12, 2) not null,
constraint chk_boletas_estado check (((estado)::text = any ((array['ACTIVA'::character varying,
'INACTIVA'::character varying])::text[]))),
constraint chk_boletas_valor_boleta_positivo check ((valor_boleta > (0)::numeric)),
constraint pk_boletas primary key (id),
constraint uk_boletas_numero_valor unique (numero_boleta, valor_boleta));

create index idx_boletas_estado on
public.boletas
    using btree (estado);

create index idx_boletas_persona on
public.boletas
    using btree (id_persona);
-- Permissions

alter table public.boletas owner to soportes_app;

grant all on
table public.boletas to soportes_app;
-- public.boletas foreign keys

alter table public.boletas add constraint fk_boletas_persona foreign key (id_persona) references public.persona(id);
