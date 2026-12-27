-- BD Postgres postgres:16.2
--OK
create table public.empresa(
    id serial not null,
    tenant varchar(10) not null,
    nit varchar(100) not null,
    razon_social varchar(100) not null,
    correo_electronico varchar(100) not null,
    fecha_registro timestamp without time zone not null,
    CONSTRAINT PK_EMPRESA primary key(id),
    CONSTRAINT UQ_EMPRESA_TENANT unique(tenant)
);

-- user_id identifies the user by the JWT subject.
create table public.tenant_users(
    tenant varchar(10) not null,
    user_id text not null,
    email varchar(100),
    CONSTRAINT PK_TENANT_USERS primary key(tenant, user_id),
    CONSTRAINT FK_TENANT_USERS_EMPRESA
        FOREIGN KEY(tenant) REFERENCES public.empresa(tenant)
);

create or replace view public.company_tenant as
select e.tenant, e.razon_social, tu.user_id
from public.empresa e
join public.tenant_users tu on e.tenant = tu.tenant;

--OK
-- drop table public.tercero;
create table public.tercero(
    id serial not null,
    tenant varchar(10),
    document_number varchar(100) not null,
	fullname varchar(200) not null,
    telephone_number varchar(100) not null,
	address_ varchar(100) not null,
	email varchar(100) not null,
	t_state varchar(100) not null,
    CONSTRAINT PK_TERCERO primary key(id),
    CONSTRAINT FK_TERCERO_EMPRESA_TENANT
        FOREIGN KEY(tenant) REFERENCES public.empresa(tenant)
);
--OK

--drop table public.service;
create table public.service(
    id serial not null,
    tenant varchar(10),
    code varchar(50) unique,
	title varchar(100) not null,
    description varchar(250),
    duration_in_minute integer not null,
    service_concurrency integer not null,
    state bool not null default true,
    CONSTRAINT PK_SERVICE primary key(id),
    CONSTRAINT FK_SERVICE_EMPRESA_TENANT
        FOREIGN KEY(tenant) REFERENCES public.empresa(tenant)
);
-- Migracion para bases existentes:
-- alter table public.service add column code varchar(50) unique;
-- alter table public.service add column state boolean not null default true;

create table public.service_availability_rule(
    id serial not null,
    tenant varchar(10),
    service_id int,
    recurrence_type varchar(10) not null,
    specific_date date,
    day_of_week varchar(9),
    start_time time without time zone,
    end_time time without time zone,
    CONSTRAINT PK_SERVICE_AVAILABILITY_RULE primary key(id),
    CONSTRAINT FK_SERVICE_AVAILABILITY_RULE_SERVICE
        FOREIGN KEY(service_id) REFERENCES public.service(id) ON DELETE CASCADE,
    CONSTRAINT FK_SERVICE_AVAILABILITY_RULE_EMPRESA_TENANT
        FOREIGN KEY(tenant) REFERENCES public.empresa(tenant),
    CONSTRAINT CK_SERVICE_AVAILABILITY_RULE_RECURRENCE CHECK (
        (recurrence_type = 'DATE' AND specific_date IS NOT NULL AND day_of_week IS NULL)
        OR (recurrence_type = 'WEEKLY' AND specific_date IS NULL AND day_of_week IS NOT NULL)
    ),
    CONSTRAINT CK_SERVICE_AVAILABILITY_RULE_TIME_RANGE CHECK (
        (start_time IS NULL AND end_time IS NULL)
        OR (start_time IS NOT NULL AND end_time IS NOT NULL AND start_time < end_time)
    )
);
-- Para bases existentes sin esta tabla, ejecutar la sentencia CREATE TABLE de arriba.
-- Si la tabla ya existe con service_id obligatorio:
-- alter table public.service_availability_rule alter column service_id drop not null;

--drop table public.service_instance;
create table public.service_instance(
    id serial not null,       
    service_id int not null,
    employee_id int,
    state varchar(10) not null default 'ACTIVE',
    CONSTRAINT PK_SERVICE_INSTANCE primary key(id),
    CONSTRAINT fk_service_instance
        FOREIGN KEY(service_id) 
        REFERENCES public.service(id),
    CONSTRAINT CK_SERVICE_INSTANCE_STATE
        CHECK (state IN ('ACTIVE', 'INACTIVE', 'ALLOW'))
);

-- Migracion para bases existentes con state boolean:
-- alter table public.service_instance
--     alter column state type varchar(10)
--     using case when state then 'ACTIVE' else 'INACTIVE' end;
-- alter table public.service_instance alter column state set default 'ACTIVE';
-- alter table public.service_instance add constraint CK_SERVICE_INSTANCE_STATE
--     check (state in ('ACTIVE', 'INACTIVE', 'ALLOW'));

--drop table public.employee;
create table public.employee(
    id serial not null,       
    tenant varchar(10),
    full_name varchar(250) not null,
    state boolean not null,
    CONSTRAINT PK_employee_INSTANCE primary key(id),
    CONSTRAINT FK_EMPLOYEE_EMPRESA_TENANT
        FOREIGN KEY(tenant) REFERENCES public.empresa(tenant)
);



drop table public.appointment_status_history;
drop table public.appointment;
create table public.appointment(
    id serial not null,       
    tenant varchar(10),
    service_id int,
    employee_id int,
	customer_id int,
	created_date timestamp without time zone not null,
	appointment_date date not null,
	appointment_time time without time zone not null,
	appointment_time_end time without time zone not null,
	updated_date timestamp without time zone not null,
    status varchar(10) not null,
    CONSTRAINT PK_appointment primary key(id),
    CONSTRAINT FK_APPOINTMENT_EMPRESA_TENANT
        FOREIGN KEY(tenant) REFERENCES public.empresa(tenant),
    CONSTRAINT FK_appointment_service FOREIGN KEY(service_id) REFERENCES public.service(id),
    CONSTRAINT FK_appointment_employee FOREIGN KEY(employee_id) REFERENCES public.employee(id)
);

create table public.appointment_status_history(
    id serial not null,
    appointment_id int not null,
    previous_status varchar(10) not null,
    new_status varchar(10) not null,
    note varchar(1000) not null,
    changed_at timestamp without time zone not null,
    CONSTRAINT PK_appointment_status_history primary key(id),
    CONSTRAINT FK_appointment_status_history_appointment
        foreign key(appointment_id) references public.appointment(id)
);

INSERT INTO public.service
(id, description, duration_in_minute, service_concurrency)
values
(nextval('service_id_seq'::regclass), 'Servicio 1', 30, 0),
(nextval('service_id_seq'::regclass), 'Servicio 2', 15, 0);

INSERT INTO public.service
(id, description, duration_in_minute, service_concurrency)
values
(nextval('service_id_seq'::regclass), 'Servicio 3', 20, 0);

drop view view_appointment;
create or replace view view_appointment as (
select 
a.id,
a.created_date,
a.appointment_date,
a.appointment_time,
a.appointment_time_end,
a.service_id,
a.employee_id,
a.tenant,
ss.title as description, 
t.id as customer_id,
t.fullname as customer_name,
t.telephone_number as customer_telephone,
t.email as customer_email,
a.status,
e.full_name as employee_name 
from appointment a
left join service ss on ss.id = a.service_id
left join tercero t on t.id = a.customer_id
left join employee e on e.id = a.employee_id
order by a.appointment_date, a.appointment_time 
);

drop view view_service_instance;
create or replace view view_service_instance as (
select si.id,e.full_name,si.state,si.employee_id,si.service_id from service_instance si
left join employee e on si.employee_id = e.id
);

select * from tercero;