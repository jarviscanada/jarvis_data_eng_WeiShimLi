-- Show table schema
\d+ retail;

-- Q1: Show first 10 rows
SELECT * FROM retail
    limit 10;

-- Q2: Check # of records
SELECT COUNT(*) FROM retail;

--Q3: number of clients (e.g. unique client ID)
SELECT COUNT(DISTINCT customer_id) FROM retail;

-- Q4: invoice date range (e.g. max/min dates)
SELECT MAX(invoice_date) as max, min(invoice_date) as min FROM retail;

--Q5: number of SKU/merchants (e.g. unique stock code)
SELECT COUNT(DISTINCT stock_code) FROM retail;

--Q6: Calculate average invoice amount excluding invoices with a negative amount
-- (e.g. canceled orders have negative amount)

SELECT AVG(invoice_amount) FROM(
    SELECT SUM(unit_price *quantity) as invoice_amount
    FROM retail
    GROUP BY invoice_no
    HAVING SUM(unit_price*quantity)>0) as AVG;

--Q7: Calculate total revenue (e.g. sum of unit_price * quantity)

SELECT SUM(unit_price *quantity) as total_revenue
FROM retail;

--Q8: Calculate total revenue by YYYYMM

SELECT TO_CHAR(invoice_date, 'YYYYMM') as year_date,SUM(unit_price *quantity) as total_revenue
FROM retail
GROUP BY year_date
ORDER BY year_date;