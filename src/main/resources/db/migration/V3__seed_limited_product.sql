WITH limited AS (
    INSERT INTO product (name, price) VALUES ('선착순 한정 상품', 10000) RETURNING id
)
INSERT INTO stock (product_id, total, available, reserved)
SELECT id, 1000, 1000, 0 FROM limited;
