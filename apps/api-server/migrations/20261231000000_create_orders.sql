set lock_timeout = '5s';
set statement_timeout = '60s';

-- API サーバーの利用者は、データの読み書きだけができる。表の作成や変更はできない。
-- これから作る表にも、自動で同じ権限が付く
alter default privileges in schema public grant select, insert, update, delete on tables to api_server;

-- 【サンプル実装】注文
create table orders (
  number text primary key,
  quantity bigint not null
);
