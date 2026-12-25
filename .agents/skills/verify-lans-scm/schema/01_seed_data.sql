-- Deterministic multi-tenant verification fixtures for isolated lans-scm instances.

INSERT INTO enterprise (id, enterpriseName, linkman, mobile, expireTime, account, password, uid, deptId) VALUES
  (9001, '蓝石衡器测试企业', '王主管', '13800009001', '2099-12-31 23:59:59', 'admin', 'pass123', 1001, 90010),
  (9002, '旁观隔离企业', '林经理', '13800009002', '2099-12-31 23:59:59', 'other_admin', 'pass123', 2001, 90020),
  (9003, '全新零配置企业', '新主管', '13800009003', '2099-12-31 23:59:59', 'fresh_admin', 'pass123', 3001, 90030);

INSERT INTO dept (id, dept_name, parent_id, type, enterpriseId, status, deleteStatus) VALUES
  (90010, '蓝石总部', 0, 0, 9001, 1, 0),
  (90011, '售后服务部', 90010, 1, 9001, 1, 0),
  (90012, '蓝石配送中心', 90010, 3, 9001, 1, 0),
  (90013, '蓝石加工中心', 90010, 6, 9001, 1, 0),
  (90020, '旁观总部', 0, 0, 9002, 1, 0),
  (90022, '旁观配送中心', 90020, 3, 9002, 1, 0),
  (90023, '旁观加工中心', 90020, 6, 9002, 1, 0),
  (90030, '全新总部', 0, 0, 9003, 1, 0),
  (90032, '全新配送中心', 90030, 3, 9003, 1, 0),
  (90033, '全新加工中心', 90030, 6, 9003, 1, 0);

INSERT INTO inventory (id, inventoryName, deptId, enterpriseId) VALUES
  (1, '成品仓', 90012, 9001),
  (2, '旁观仓', 90022, 9002),
  (3, '全新仓', 90032, 9003);

INSERT INTO role (id, name, tag, remark, editable, deleteStatus) VALUES
  (1, '超级管理员', 'role_sys', '系统超管', 0, 0),
  (2, '企业管理员', 'role_qygly', '企业管理员', 0, 0),
  (3, '售后服务专员', 'role_service', '可访问服务工单', 1, 0),
  (4, '普通仓库员', 'role_plain', '无服务管理权限', 1, 0);

INSERT INTO `user` (id, nickname, username, password, deleteStatus, enterpriseId, enabled, dept_id, mobile) VALUES
  (1001, '王主管', 'admin', 'pass123', 0, 9001, 1, 90010, '13800001001'),
  (1002, '陈芳', 'chenfang', 'pass123', 0, 9001, 1, 90011, '13800001002'),
  (1003, '李强', 'liqiang', 'pass123', 0, 9001, 1, 90011, '13800001003'),
  (1004, '赵磊', 'zhaolei', 'pass123', 0, 9001, 1, 90011, '13800001004'),
  (1005, '周婷', 'zhouting', 'pass123', 0, 9001, 1, 90010, '13800001005'),
  (2001, '旁观管理员', 'other_admin', 'pass123', 0, 9002, 1, 90020, '13800002001'),
  (3001, '新企业管理员', 'fresh_admin', 'pass123', 0, 9003, 1, 90030, '13800003001');

INSERT INTO user_role (userId, roleId, enterpriseId) VALUES
  (1001, 2, 9001),
  (1002, 3, 9001),
  (1003, 3, 9001),
  (1004, 3, 9001),
  (1005, 4, 9001),
  (2001, 2, 9002),
  (3001, 2, 9003);

-- Baseline menus existing on qoder-feat-1
INSERT INTO menu (id, name, path, component, title, type, icon, showLink, `rank`, deleteStatus, parent_id, keepAlive) VALUES
  (10, 'CustomerDir', '/customer', '', '客户管理', 0, 'ep:user', 1, 10, 0, 0, 0),
  (11, 'CustomerHome', '/customer/home', 'customer/home.vue', '客户档案', 1, 'ep:user', 1, 11, 0, 10, 0);

INSERT INTO menu_role (menu_id, role_id) VALUES
  (11, 1),
  (11, 2),
  (11, 3),
  (11, 4);

INSERT INTO customer_type (id, name, enterpriseId, path, parentId) VALUES
  (101, '经销客户', 9001, '101', 0),
  (201, '旁观客户类', 9002, '201', 0);

INSERT INTO customer_are (id, name, enterpriseId, ps) VALUES
  (101, '华东区', 9001, '测试区域'),
  (201, '华南区', 9002, '旁观区域');

INSERT INTO customer (id, name, jp, enterpriseId, code, custTypePath, mobile, linkman, address, custTypeId, custAreId, parentId) VALUES
  (5001, '杭州精衡仪器有限公司', 'hzjhyqyxgs', 9001, 'C-9001', '101', '13957100001', '张伟', '杭州市滨江区江南大道100号', 101, 101, 0),
  (5002, '宁波海通水产加工厂', 'nbhtscjgc', 9001, 'C-9002', '101', '13957400002', '刘敏', '宁波市北仑区海通路88号', 101, 101, 0),
  (5003, '苏州恒达食品配送中心', 'szhdsppszx', 9001, 'C-9003', '101', '13951200003', '孙涛', '苏州市工业园区星湖街66号', 101, 101, 0),
  (6001, '旁观客户电子有限公司', 'pgkhdzyxgs', 9002, 'C-9009', '201', '13900009999', '林总', '深圳市南山区科技园', 201, 201, 0);

INSERT INTO goods (id, name, code, jp, spec, fullSpec, sn, saleType, status, deleteStatus, enterpriseId) VALUES
  (7001, 'ACS-30 防水计重电子秤', 'G-ACS30', 'acs30', '30kg/5g', '30kg/5g 不锈钢', 1, 1, 1, 0, 9001),
  (7002, 'TCS-150 工业台秤', 'G-TCS150', 'tcs150', '150kg/20g', '150kg/20g 碳钢', 1, 1, 1, 0, 9001),
  (7003, '30kg 称重传感器', 'P-LC30', 'czcgq', '30kg', '30kg IP67', 0, 2, 1, 0, 9001),
  (7004, '5V/1A 原装电源适配器', 'P-PWR5V', 'dyspq', '5V/1A', '5V/1A 国标', 0, 2, 1, 0, 9001),
  (7005, '不锈钢防水脚垫', 'P-FOOT', 'fsjd', 'M8', 'M8 四只装', 0, 2, 1, 0, 9001),
  (8001, '旁观企业专用电子秤', 'G-OTHER', 'pgqyc', '15kg', '15kg', 1, 1, 1, 0, 9002);

INSERT INTO task_serial_product (id, goodsId, goodsName, serialCode, enterpriseId, canuse, inventoryId, inventoryName, rkCode) VALUES
  (8101, 7001, 'ACS-30 防水计重电子秤', 'SN240655', 9001, 0, 1, '成品仓', 'RK-20260101'),
  (8102, 7002, 'TCS-150 工业台秤', 'sn 240888', 9001, 0, 1, '成品仓', 'RK-20260201'),
  (8103, 7001, 'ACS-30 防水计重电子秤', 'SN240901', 9001, 0, 1, '成品仓', 'RK-20260301'),
  (8201, 8001, '旁观企业专用电子秤', 'SN999001', 9002, 0, 2, '旁观仓', 'RK-9002001');

INSERT INTO orders_sale (id, code, customerId, customerName, enterpriseId, count, sum, createBy) VALUES
  (9101, 'XS20261101001', 5001, '杭州精衡仪器有限公司', 9001, 3, 210.00, '王主管'),
  (9102, 'XS20261205002', 5002, '宁波海通水产加工厂', 9001, 2, 0.00, '王主管'),
  (9201, 'XS20261201999', 6001, '旁观客户电子有限公司', 9002, 1, 180.00, '旁观管理员');

INSERT INTO orders_sale_outinv (id, code, orderSaleId, orderSaleCode, customerId, customerName, settleCustomerId, settleCustomerName, dbilldate, createBy, count, countTotal, returnCount, sum, enterpriseId) VALUES
  (9501, 'CK20261210001', 9101, 'XS20261101001', 5001, '杭州精衡仪器有限公司', 5001, '杭州精衡仪器有限公司', '2026-12-10', '王主管', 3, 3, 0, 210.00, 9001),
  (9502, 'CK20261215002', 9102, 'XS20261205002', 5002, '宁波海通水产加工厂', 5002, '宁波海通水产加工厂', '2026-12-15', '王主管', 2, 2, 0, 0.00, 9001),
  (9601, 'CK20261212999', 9201, 'XS20261201999', 6001, '旁观客户电子有限公司', 6001, '旁观客户电子有限公司', '2026-12-12', '旁观管理员', 1, 1, 0, 180.00, 9002);

INSERT INTO order_item_saleinvout (id, goodsId, goodsName, goodsUnit, goodsSpec, orderCount, invOutCount, returnCount, price, sum, orderId, sn, saleType) VALUES
  (9511, 7003, '30kg 称重传感器', '个', '30kg', 2, 2, 0, 85.00, 170.00, 9501, 0, 2),
  (9512, 7004, '5V/1A 原装电源适配器', '个', '5V/1A', 1, 1, 0, 40.00, 40.00, 9501, 0, 2),
  (9521, 7005, '不锈钢防水脚垫', '套', 'M8', 2, 2, 0, 0.00, 0.00, 9502, 0, 4),
  (9611, 8001, '旁观企业专用电子秤', '台', '15kg', 1, 1, 0, 180.00, 180.00, 9601, 1, 1);

INSERT INTO orders_sale_return (id, code, orderSaleId, orderSaleCode, orderoutinvId, customerId, customerName, linkman, linkphone, reason, count, totalCount, sum, createBy, enterpriseId) VALUES
  (9701, 'TH20261216001', 9101, 'XS20261101001', 9501, 5001, '杭州精衡仪器有限公司', '张伟', '13957100001', '外观锈蚀退回', 1, 1, 85.00, '王主管', 9001);

INSERT INTO order_item_sale_return (id, orderId, saleOrderId, goodsId, goodsName, goodsSpec, goodsUnit, saleType, price, count, sum, enterpriseId) VALUES
  (9711, 9701, 9101, 7003, '30kg 称重传感器', '30kg', '个', 2, 85.00, 1, 85.00, 9001);

INSERT INTO orders_exchange (id, code, orderoutinvId, orderoutinvCode, orderSaleId, orderSaleCode, customerId, customerName, linkman, linkphone, count, sum, oldSum, reason, createBy, enterpriseId) VALUES
  (9801, 'HH20261218001', 9501, 'CK20261210001', 9101, 'XS20261101001', 5001, '杭州精衡仪器有限公司', '张伟', '13957100001', 1, 480.00, 480.00, '返厂无法修复整机换新', '王主管', 9001);

INSERT INTO order_item_exchange (id, orderId, orderoutinvId, orderSaleId, goodsId, goodsName, goodsSpec, goodsUnit, saleType, sn, price, count, sum, serialCode, oldGoodsId, oldGoodsName, oldGoodsSpec, oldGoodsUnit, oldSaleType, oldSn, oldPrice, oldSum, oldSerialCode, enterpriseId) VALUES
  (9811, 9801, 9501, 9101, 7001, 'ACS-30 防水计重电子秤', '30kg/5g', '台', 1, 1, 480.00, 1, 480.00, 'SN240901', 7001, 'ACS-30 防水计重电子秤', '30kg/5g', '台', 1, 1, 480.00, 480.00, 'SN240655', 9001);
