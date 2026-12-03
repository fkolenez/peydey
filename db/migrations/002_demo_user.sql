INSERT INTO app_user (name, email, password_hash, monthly_salary, monthly_hours)
SELECT 'Conta Demo', 'demo@peydey.test',
       '$2y$10$3Ec4TI69voImyFQhRiwCWuG9BrgtVa43thPUf.CO5CNanH2Zj.KoK',
       3520.00, 176
WHERE NOT EXISTS (SELECT 1 FROM app_user WHERE email = 'demo@peydey.test');
