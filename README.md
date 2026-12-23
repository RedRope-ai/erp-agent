# 聚源进销存

本项目基于 [ruoyi-vue-pro](https://github.com/YunaiV/ruoyi-vue-pro) 二次开发，在 `master-jdk17` 底座上补齐可演示的进销存 ERP（`yudao-module-erp`）。

上游仓库：<https://github.com/YunaiV/ruoyi-vue-pro>  
上游分支：`master-jdk17`

系统品牌仍叫 **聚源进销存**，默认租户 **聚源贸易**。演示主路径已切到 **小型外贸中间商直运**：客户询价/下单后找工厂采购，工厂直发给客户或指定港口，货不进自有仓库。库存三量与移动加权仍保留，用于直发仓成对过账后核对净结存为 0，不再以粮油/办公自有仓闭环作为面试主路径。酒店用品场景不做。

## 已实现功能

当前阶段聚焦采购 + 销售库存闭环：

- **库存三量模型**：现存量 `count`、预占量 `reserved_count`、在途量 `in_transit_count`；可用量 `available = count - reserved_count`（不落库）
- **销售订单预占与释放**：审核时按订单行仓库预占可用量，出库审核从预占转为实出
- **采购在途跟踪**：审核时增加在途，入库审核从在途转为实入
- **订单行仓库维度**：销售/采购订单行绑定 `warehouse_id`，出入库仓必须与订单行一致
- **库存流水记录**：出入库台账在库存更新后回读现存量再写入流水
- **直运销售订单**：`business_mode=直运` 时审核不预占；按行工厂拆单生成工厂直发采购；直发过账同一事务入库+出库，直发仓净结存 0
- **跟单节点**：直运审核后自动生成下单→收款 9 个节点，列表展示当前节点/逾期
- **T/T 定金**：定金挂销售订单、尾款挂出库；已收只统计已审核收款

## 技术栈

| 层 | 技术 |
|----|------|
| 后端 | Spring Boot 3.5、MyBatis-Plus、JDK 17 |
| 数据 | MySQL 8、Redis |
| 前端 | Vue 3、Vite、Element Plus、pnpm |

## 本地启动

### 1. 数据库准备

创建库 `ruoyi-vue-pro`（字符集 `utf8mb4`），按顺序导入：

1. `sql/mysql/ruoyi-vue-pro.sql` — 框架基础表
2. `sql/mysql/erp-schema-from-do.sql` — ERP 模块表，已包含库存三量字段
3. `sql/mysql/erp-phase0-menu-scope.sql` — ERP 菜单与权限
4. `sql/mysql/erp-p0-branding.sql` — 聚源品牌、隐藏开发者菜单、ERP 业务图标
5. `sql/mysql/erp-dropship-0-menu.sql` — 停用自有仓作业菜单，启用收付款
6. `sql/mysql/erp-dropship-0-master.sql` — 直发仓标记、供应商类型、客户国别/币种（可重复执行）
7. `sql/mysql/erp-dropship-demo.sql` — 外贸直运主数据（直发仓、Mueller、佛山南海厨具厂、竹纤维砧板等）
8. `sql/mysql/erp-dropship-3-direct-ship.sql` — 直运订单与直发过账字段、业务模式字典
9. `sql/mysql/erp-dropship-4-milestone.sql` — 跟单节点表与字典
10. `sql/mysql/erp-dropship-5-tt.sql` — T/T 定金/尾款字段、付款条款字典、已审收付款重算

`sql/mysql/erp-phase1-stock-three-qty.sql` 是阶段 1 的增量脚本，三量字段已并入 `erp-schema-from-do.sql`，**新建库时不要执行**，否则会报字段已存在。外贸字段同样已并入 schema；`erp-dropship-0-master.sql` 与阶段 3–5 脚本用 information_schema 判断列是否存在，空库/已有库都可再跑一遍。

已有库升级外贸直运：执行第 5–10 步即可。连接信息见 `yudao-server/src/main/resources/application-local.yaml`。

启动 Redis（默认 `127.0.0.1:6379`）。

### 2. 后端

需要 JDK 17 与 Maven。

```bash
mvn -pl yudao-server -am -DskipTests package
java -jar yudao-server/target/yudao-server.jar
```

默认端口 `48080`。

### 3. 前端

```bash
cd yudao-ui-admin-vue3
pnpm install
pnpm dev
```

## License

本项目采用 MIT License，`LICENSE` 文件继承自 ruoyi-vue-pro，并保留其原版权声明（Copyright (c) 2021 ruoyi-vue-pro）。
