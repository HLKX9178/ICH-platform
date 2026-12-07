-- ============================================================
-- V9 · 商城演示数据
-- 目的：前台商品列表有内容，下单链路可立刻演示
-- 全部带 not exists 守卫，重复执行不会插重
-- ============================================================

-- ------------------------------------------------------------
-- 商品：陈守拙 2 件（已通过并上架）、沈青禾 1 件（已通过上架）、
--       林砚秋 1 件（待审核，用于后台审核队列）、陈守拙 1 件（已通过未上架）
-- ------------------------------------------------------------

insert into product (inheritor_id, project_id, name, category, cover, summary,
                     description, craft, meaning, notice, price, stock, sales, on_shelf,
                     audit_status, reviewer_id, reviewed_at)
select i.id, p.id, '苏绣·缠枝莲团扇', 'CRAFT', '/files/demo/product-fan.jpg',
       '双面绣团扇，缠枝莲纹样，含收藏盒',
       '<p>直径 24cm，真丝双面绣，配竹制扇柄与锦盒。</p>',
       '以平针打底、套针过渡，花瓣边缘用接针压边，共 12 色线',
       '缠枝莲寓意"连绵不断"，常用于祝福家业绵长',
       '手工制品存在轻微色差；下单后 7 天内发货，不支持无理由退货',
       268.00, 12, 0, true, 'PASSED', a.id, now()
from inheritor_profile i, account ia, heritage_project p, account a
where i.account_id = ia.id and ia.username = 'inheritor01'
  and p.name = '苏绣' and a.username = 'admin'
  and not exists (select 1 from product pr where pr.name = '苏绣·缠枝莲团扇' and pr.inheritor_id = i.id);

insert into product (inheritor_id, project_id, name, category, cover, summary,
                     description, craft, meaning, notice, price, stock, sales, on_shelf,
                     audit_status, reviewer_id, reviewed_at)
select i.id, p.id, '双面绣·猫 摆件', 'CRAFT', '/files/demo/product-cat.jpg',
       '代表作同款摆件，双面异色',
       '<p>含实木底座，尺寸 18×18cm。</p>',
       '双面异色绣，正反两面分别为狸花与雪团',
       '猫在江南民间寓"耄耋"，取长寿之意',
       '限量 3 件，售完不再补货',
       1980.00, 3, 0, true, 'PASSED', a.id, now()
from inheritor_profile i, account ia, heritage_project p, account a
where i.account_id = ia.id and ia.username = 'inheritor01'
  and p.name = '苏绣' and a.username = 'admin'
  and not exists (select 1 from product pr where pr.name = '双面绣·猫 摆件' and pr.inheritor_id = i.id);

insert into product (inheritor_id, project_id, name, category, cover, summary,
                     description, craft, meaning, price, stock, sales, on_shelf,
                     audit_status, reviewer_id, reviewed_at)
select i.id, p.id, '平针绣·荷花 书签', 'STATIONERY', '/files/demo/product-bookmark.jpg',
       '真丝书签，单件独立包装',
       '<p>尺寸 5×15cm，配流苏。</p>',
       '平针退晕九层，花瓣由深至浅',
       '荷花寓"清正"，是文人常用的馈赠题材',
       128.00, 20, 0, true, 'PASSED', a.id, now()
from inheritor_profile i, account ia, heritage_project p, account a
where i.account_id = ia.id and ia.username = 'inheritor02'
  and p.name = '苏绣' and a.username = 'admin'
  and not exists (select 1 from product pr where pr.name = '平针绣·荷花 书签' and pr.inheritor_id = i.id);

insert into product (inheritor_id, project_id, name, category, cover, summary,
                     description, craft, price, stock, sales, on_shelf, audit_status)
select i.id, p.id, '乱针绣·水巷 钥匙扣', 'ACCESSORY', '/files/demo/product-keyring.jpg',
       '乱针绣小件，随身携带',
       '<p>尺寸 6×6cm，金属扣件。</p>',
       '长短交叉针模拟水面碎光',
       68.00, 30, 0, false, 'PENDING'
from inheritor_profile i, account ia, heritage_project p
where i.account_id = ia.id and ia.username = 'inheritor03'
  and p.name = '苏绣'
  and not exists (select 1 from product pr where pr.name = '乱针绣·水巷 钥匙扣' and pr.inheritor_id = i.id);

-- 已通过但未上架：验证"审核通过 ≠ 前台可见"
insert into product (inheritor_id, project_id, name, category, cover, summary,
                     price, stock, sales, on_shelf, audit_status, reviewer_id, reviewed_at)
select i.id, p.id, '苏绣·云纹 手帕', 'CRAFT', '/files/demo/product-hanky.jpg',
       '已通过审核但尚未上架（用于验证上架开关）',
       88.00, 50, 0, false, 'PASSED', a.id, now()
from inheritor_profile i, account ia, heritage_project p, account a
where i.account_id = ia.id and ia.username = 'inheritor01'
  and p.name = '苏绣' and a.username = 'admin'
  and not exists (select 1 from product pr where pr.name = '苏绣·云纹 手帕' and pr.inheritor_id = i.id);

-- ------------------------------------------------------------
-- 商品图集（团扇两图，其余一张）
-- ------------------------------------------------------------

insert into product_image (product_id, url, caption, sort_order)
select pr.id, '/files/demo/product-fan-1.jpg', '正面·缠枝莲', 0
from product pr
where pr.name = '苏绣·缠枝莲团扇'
  and not exists (select 1 from product_image pi where pi.product_id = pr.id and pi.url = '/files/demo/product-fan-1.jpg');

insert into product_image (product_id, url, caption, sort_order)
select pr.id, '/files/demo/product-fan-2.jpg', '背面·同纹异色', 1
from product pr
where pr.name = '苏绣·缠枝莲团扇'
  and not exists (select 1 from product_image pi where pi.product_id = pr.id and pi.url = '/files/demo/product-fan-2.jpg');

insert into product_image (product_id, url, caption, sort_order)
select pr.id, '/files/demo/product-cat-1.jpg', '主体', 0
from product pr
where pr.name = '双面绣·猫 摆件'
  and not exists (select 1 from product_image pi where pi.product_id = pr.id and pi.url = '/files/demo/product-cat-1.jpg');

-- ------------------------------------------------------------
-- 演示地址（普通用户 1 条默认地址）
-- ------------------------------------------------------------

insert into address (account_id, receiver_name, phone, region_code, region_text, detail, is_default)
select a.id, '演示用户', '138****0000', '330100', '浙江省 杭州市 西湖区', '文三路 100 号 3 幢 501', true
from account a
where a.username = 'user01'
  and not exists (select 1 from address ad where ad.account_id = a.id and ad.detail = '文三路 100 号 3 幢 501');
