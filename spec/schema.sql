-- app-gens 1.0.0 | PostgreSQL | Apply once to an empty test schema.
BEGIN;

CREATE TABLE public.products (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku varchar(64) NOT NULL UNIQUE,
    name varchar(200) NOT NULL,
    available_quantity integer NOT NULL,
    CONSTRAINT products_id_positive CHECK (id > 0),
    CONSTRAINT products_sku_format CHECK (sku ~ '^[A-Z0-9-]{1,64}$'),
    CONSTRAINT products_name_nonempty CHECK (length(name) > 0),
    CONSTRAINT products_stock_nonnegative CHECK (available_quantity >= 0)
);

CREATE TABLE public.reservations (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id integer NOT NULL REFERENCES public.products(id) ON DELETE RESTRICT,
    quantity integer NOT NULL,
    status varchar(9) NOT NULL,
    idempotency_key varchar(64) NOT NULL UNIQUE,
    CONSTRAINT reservations_id_positive CHECK (id > 0),
    CONSTRAINT reservations_quantity_range CHECK (quantity BETWEEN 1 AND 1000),
    CONSTRAINT reservations_status_valid CHECK (status IN ('ACTIVE', 'CANCELLED')),
    CONSTRAINT reservations_key_format CHECK (idempotency_key ~ '^[A-Za-z0-9_-]{1,64}$')
);

CREATE INDEX reservations_product_id_idx ON public.reservations (product_id);
COMMIT;
