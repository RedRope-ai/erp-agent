# ERP Phase 0 基线

这份文档描述 `master-jdk17` 上芋道 ERP 的开箱行为。采购入库、销售出库、审核改库存，都是上游已经写好的流程。本轮只打开模块、收紧菜单、补上开源包里缺失的表结构，并记下后续 Phase 1 该改哪里。没有实现预占、在途、可用量，也没有实现成本。

## 粘贴用事实卡

后续 prompt 直接用下面这些名字，避免和 JDK 8 的默认 `master`、或 `master-jdk25` 混在一起。

| 项 | 值 |
| --- | --- |
| 上游仓库 | https://github.com/YunaiV/ruoyi-vue-pro |
| 上游分支 | `master-jdk17` |
| 上游提交 | `2601c832abc997d86879f6901dcaaadd0aa65810`（`fix(build): 调整 Milo BOM 作用域并修复一键改包`） |
| 许可证 | MIT，文件 `LICENSE`，版权行 `Copyright (c) 2021 ruoyi-vue-pro` |
| 私有仓库工作分支 | `cursor/erp-phase0-baseline-067d` |
| 分支内容从哪来 | 上述 `master-jdk17` 提交，没有检出 GitHub 默认 `master` |
| 后端版本号 | `revision` = `2026.11-SNAPSHOT` |
| JDK | `pom.xml` 的 `java.version` = **17**（源码/目标都是 17） |
| Spring Boot | `pom.xml` 的 `spring.boot.version` = **3.5.16**。根 `README.md` 框架表仍印着 3.5.15，以 pom 为准 |
| 前端仓库 | https://github.com/yudaocode/yudao-ui-admin-vue3 ，分支 `master` |
| 前端提交 | `09932226b1a2350dabbbad4b2e9ea52855a1d86d`，已放进本仓库目录 `yudao-ui-admin-vue3/` |
| Vue | **3.5.41**（`yudao-ui-admin-vue3/pnpm-workspace.yaml` 的 catalog） |
| Element Plus | **2.14.4**（同一 catalog） |
| Vite | **8.2.1**（`package.json` devDependencies） |
| vue-router / pinia | 5.2.0 / 4.0.2 |
| 前端包版本 | `2026.11-snapshot` |
| 不用的前端 | `yudao-ui-admin-vben`、`yudao-ui-admin-vue2` |
| 后端端口 | `48080`（`yudao-server` 的 `application-local.yaml`） |
| 前端 dev | `http://localhost:5173`，接口 `http://localhost:48080/admin-api` |
| 演示账号 | 租户「芋道源码」，用户 `admin`，密码 `admin123`（前端 `.env` 的默认值） |

## 本轮相对上游改了什么

上游业务代码没有改。库存仍是 `erp_stock.count` 一个数。

| 文件 | 改动 |
| --- | --- |
| `pom.xml` | 取消 `yudao-module-erp` 的注释。member、bpm、mall、crm、wms、iot、mes、hrm 等保持注释 |
| `yudao-server/pom.xml` | 增加对 `yudao-module-erp` 的依赖。其它业务模块依赖保持注释 |
| `yudao-module-system`、`yudao-module-infra` | 上游默认就是打开的，本轮没有再打开别的模块。`yudao-module-erp` 的 pom 只依赖 `yudao-module-system`，不依赖 bpm，所以没有打开工作流 |
| `sql/mysql/erp-schema-from-do.sql` | 按 DO 整理的 33 张 `erp_*` 表。开源 `ruoyi-vue-pro.sql` 里没有这些 `CREATE TABLE`。官方文档上的 erp SQL 压缩包不在开源仓库里，本轮没有使用那份脚本 |
| `sql/mysql/erp-phase0-menu-scope.sql` | 登录后只留「系统管理」和采购入库 / 销售出库要用的 ERP 菜单。WMS 以及商城、CRM、MES、IoT、AI 等一级菜单设为停用 |
| `yudao-ui-admin-vue3/` | 原样放入官方 Vue3 管理端 `master`。只改了 `.env.local`：API 加密关掉（对齐后端 `yudao.api-encrypt.enable=false`），端口从 80 改成 5173 |
| `yudao-module-erp/.../ErpStockServiceImplTest.java` | 锁住开箱库存增减和「条件更新返回 0」这条超卖失败路径 |
| `docs/erp-baseline.md` | 本文件 |

`yudao-module-wms` 仍在根 pom 里被注释，也没有把 WMS 库存并进 `erp_stock`。

## 启用 ERP 的接线

官方说明在 https://doc.iocoder.cn/erp/build/ 。本轮按那个说明做了前两步里属于开源仓库的部分，并补了开源 SQL 缺的表。

1. 根 `pom.xml` 的 `<modules>` 里，`<module>yudao-module-erp</module>` 已取消注释。
2. `yudao-server/pom.xml` 已加入：

```xml
<dependency>
    <groupId>cn.iocoder.boot</groupId>
    <artifactId>yudao-module-erp</artifactId>
    <version>${revision}</version>
</dependency>
```

3. IDEA 里对根 pom 执行 Reload Maven Projects。命令行等价于在仓库根目录、`JAVA_HOME` 指向 JDK 17 后执行 `mvn -pl yudao-server -am -DskipTests package`。
4. 导入 SQL，顺序见下一节。菜单脚本会把用不到的模块从登录菜单里拿掉。
5. 前端不需要再改路由表。`src/utils/routerHelper.ts` 用 `import.meta.glob('../views/**/*.{vue,tsx}')`，菜单字段 `component` 为 `erp/purchase/in/index` 时解析到 `src/views/erp/purchase/in/index.vue`。其它模块的 vue 文件还在目录里，菜单停用后不会进登录后的路由。

BPM 没有打开。`application.yaml` 里有 `flowable:` 配置，但 `flowable-spring-boot-starter-process` 只在 `yudao-module-bpm` 的 pom 里。ERP 审核不走 Flowable。

## 怎么把后端和 Vue3 前端一起跑起来

依赖：JDK 17、Maven、MySQL 5.7/8.0+、Redis。本地 profile 排除了 Quartz 自动配置，所以不必先导入 `sql/mysql/quartz.sql`。

MySQL 与本仓库 `application-local.yaml` 一致：

- 库名 `ruoyi-vue-pro`
- 地址 `127.0.0.1:3306`
- 用户 `root`，密码 `123456`
- JDBC 走 TCP。Ubuntu 上 `root@localhost` 若是 `auth_socket`，需要另有 `root@127.0.0.1` 用密码登录，否则后端连不上。

Redis：`127.0.0.1:6379`，database 0，无密码。登录令牌和 ERP 单号（`ErpNoRedisDAO`）都要用它。

按这个顺序导入：

```bash
mysql -h127.0.0.1 -uroot -p123456 --default-character-set=utf8mb4 \
  -e "CREATE DATABASE IF NOT EXISTS \`ruoyi-vue-pro\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -h127.0.0.1 -uroot -p123456 --default-character-set=utf8mb4 ruoyi-vue-pro \
  < sql/mysql/ruoyi-vue-pro.sql
mysql -h127.0.0.1 -uroot -p123456 --default-character-set=utf8mb4 ruoyi-vue-pro \
  < sql/mysql/erp-schema-from-do.sql
mysql -h127.0.0.1 -uroot -p123456 --default-character-set=utf8mb4 ruoyi-vue-pro \
  < sql/mysql/erp-phase0-menu-scope.sql
```

`erp-schema-from-do.sql` 的字符串长度、`decimal(24,6)` 和普通索引是按 DO 推出来的，用来把模块跑起来。它可能和未公开的官方 erp 脚本不一致。每张表都有 `tenant_id`：Java 实体继承的是 `BaseDO`，没有这个字段，也没有 `@TenantIgnore`，`TenantDatabaseInterceptor` 仍会给 SQL 拼上租户条件。

后端：

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
mvn -pl yudao-server -am -DskipTests package
java -jar yudao-server/target/yudao-server.jar
```

在仓库根目录执行 `mvn -pl yudao-server spring-boot:run` 会报找不到 `spring-boot` 插件前缀，因为插件声明在 `yudao-server/pom.xml`，不在聚合 pom。IDEA 直接运行 `cn.iocoder.yudao.server.YudaoServerApplication` 即可，效果和上面的 jar 相同。

`application.yaml` 的 `spring.profiles.active` 已是 `local`。接口文档：`http://127.0.0.1:48080/swagger-ui`。ERP 分组由 `ErpWebConfiguration` 注册。

前端（目录 `yudao-ui-admin-vue3`，Node `^22.22.1 || >=24`，pnpm `>=10.28`）：

```bash
cd yudao-ui-admin-vue3
pnpm install
pnpm dev
```

`package.json` 的 `dev` 是 `vite --mode env.local`。`.env.local` 里：

- `VITE_BASE_URL='http://localhost:48080'`
- `VITE_API_URL=/admin-api`
- `VITE_APP_CAPTCHA_ENABLE=false`（与 `application-local.yaml` 的 `yudao.captcha.enable=false` 一致）
- `VITE_APP_API_ENCRYPT_ENABLE=false`（根 `.env` 默认是 `true`，本地后端加密是关的）
- `VITE_PORT=5173`（上游 `.env` 写的是 80）

浏览器打开 `http://localhost:5173`。登录后应只看到「系统管理」和「ERP 系统」。ERP 里保留：首页、产品、仓库、产品库存、出入库明细、供应商、采购订单、采购入库、客户、销售订单、销售出库、结算账户。其它入库、其它出库、调拨、盘点、采购退货、销售退货、付款单、收款单的菜单是停用的，代码还在。

## 开箱业务清单（类、表、方法）

包根：`yudao-module-erp/src/main/java/cn/iocoder/yudao/module/erp`。

审核枚举只有两个值，定义在 `enums/ErpAuditStatus.java`：

| 枚举 | 值 | 界面文案 |
| --- | --- | --- |
| `PROCESS` | 10 | 未审核 |
| `APPROVE` | 20 | 已审核 |

枚举注释写明：现在没有草稿、驳回，也没有接入工作流；反审核就是把状态从 20 改回 10。状态更新都走各 Mapper 的 `updateByIdAndStatus(id, 旧状态, 新状态)`，条件是 `id` 且 `status` 仍等于读到的旧值，更新行数为 0 则失败。这是单据状态上的比较更新，不是库存版本号。

单号在 `dal/redis/no/ErpNoRedisDAO.java`，Redis 自增：采购订单 `CGDD`，采购入库 `CGRK`，销售订单 `XSDD`，销售出库 `XSCK`。

### 采购

| 角色 | 类 | 表 | 关键方法 |
| --- | --- | --- | --- |
| 订单 | `service/purchase/ErpPurchaseOrderServiceImpl` | `erp_purchase_order`、`erp_purchase_order_items` | `updatePurchaseOrderStatus`：只改状态。已有入库数量或退货数量时不允许反审核。不写库存 |
| 订单项数量 | 同上 | `erp_purchase_order_items.in_count` / `return_count` | `updatePurchaseOrderInCount`、`updatePurchaseOrderReturnCount` |
| 入库 | `service/purchase/ErpPurchaseInServiceImpl` | `erp_purchase_in`、`erp_purchase_in_items` | `updatePurchaseInStatus`：审核时按明细 `count` 增加库存，业务类型 70；反审核写 71 并扣回。然后重算订单入库数量 |
| 入库进度 | 同上 `updatePurchaseOrderInCount` | 订单项 | 已审核入库单的数量写入 `in_count`。全部入库单（含未审核）合计不得超过订单项数量 |
| 接口 | `controller/admin/purchase/ErpPurchaseOrderController` `@RequestMapping("/erp/purchase-order")` | | `PUT /update-status` |
| 接口 | `controller/admin/purchase/ErpPurchaseInController` `@RequestMapping("/erp/purchase-in")` | | `PUT /update-status` |
| 退货（菜单已停，代码还在） | `ErpPurchaseReturnServiceImpl` | `erp_purchase_return`、`erp_purchase_return_items` | 审核扣库存，类型 80；反审核 81 |

新建单据时 `setStatus(ErpAuditStatus.PROCESS)`，也就是 10。审核之前改不了库存。

### 销售

| 角色 | 类 | 表 | 关键方法 |
| --- | --- | --- | --- |
| 订单 | `service/sale/ErpSaleOrderServiceImpl` | `erp_sale_order`、`erp_sale_order_items` | `updateSaleOrderStatus`：只改状态。不预占库存 |
| 出库 | `service/sale/ErpSaleOutServiceImpl` | `erp_sale_out`、`erp_sale_out_items` | `updateSaleOutStatus`：审核时数量取负，类型 50；反审核类型 51，把数量加回 |
| 出库进度 | 同上 `updateSaleOrderOutCount` | `erp_sale_order_items.out_count` | 创建或修改出库单时，按该订单下**全部**出库单汇总，不区分是否已审核。审核方法本身不再重算 `out_count` |
| 接口 | `ErpSaleOrderController` `/erp/sale-order` | | `PUT /update-status` |
| 接口 | `ErpSaleOutController` `/erp/sale-out` | | `PUT /update-status` |
| 退货（菜单已停，代码还在） | `ErpSaleReturnServiceImpl` | `erp_sale_return`、`erp_sale_return_items` | 审核加库存，类型 60；反审核 61 |

采购入库的 `in_count` 只统计已审核入库单；销售出库的 `out_count` 在保存出库单时就把未审核单据算进去。这是上游现有差异，本轮没有改。

### 库存与台账

| 角色 | 类 | 表 | 关键方法 |
| --- | --- | --- | --- |
| 结存 | `service/stock/ErpStockServiceImpl` | `erp_stock` | `updateStockCountIncrement(productId, warehouseId, count)` |
| 结存 SQL | `dal/mysql/stock/ErpStockMapper` | `erp_stock.count` | `updateCountIncrement` |
| 台账 | `service/stock/ErpStockRecordServiceImpl` | `erp_stock_record` | `createStockRecord`：先改结存，再插入一条明细，`total_count` 用改前内存值加本次 `count` |
| 查询 | `ErpStockController` `/erp/stock`，`ErpStockRecordController` `/erp/stock-record` | | 只读。没有手工改结存的接口 |
| 其它入库/出库、调拨、盘点 | `ErpStockInServiceImpl`、`ErpStockOutServiceImpl`、`ErpStockMoveServiceImpl`、`ErpStockCheckServiceImpl` | `erp_stock_in(_item)`、`erp_stock_out(_item)`、`erp_stock_move(_item)`、`erp_stock_check(_item)` | 都是审核时调用 `createStockRecord`。菜单在本阶段停用 |

`erp_stock` 的业务列只有 `id`、`product_id`、`warehouse_id`、`count`。没有 `reserved`、`in_transit`、`available`，没有批次、序列号、单位成本。

`erp_stock_record` 的业务列：`product_id`、`warehouse_id`、`count`（入正出负）、`total_count`、`biz_type`、`biz_id`、`biz_item_id`、`biz_no`。

`ErpStockRecordBizTypeEnum`：其它入 10/11，其它出 20/21，调拨入 30/31，调拨出 32/33，盘盈 40/41，盘亏 42/43，销售出库 50/51，销售退货 60/61，采购入库 70/71，采购退货 80/81。

结存规则（`ErpStockServiceImpl`）：

- `NEGATIVE_STOCK_COUNT_ENABLE = false`，写死在代码里，注释写着以后再做成数据库配置。
- 没有该产品+仓库的行时，先插入 `count = 0`，再做增量。
- 增量后会小于 0 时，在更新前抛 `STOCK_COUNT_NEGATIVE`（错误码 `1_030_404_000`）。
- 真正落库是 `UPDATE erp_stock SET count = count ± ? WHERE id = ?`。扣减且不允许负数时多一个 `AND count >= abs(delta)`。更新行数为 0 则抛 `STOCK_COUNT_NEGATIVE2`（`1_030_404_001`）。
- 返回给台账的最新库存是「读到的 count + 本次 delta」，不是更新后再查出来的值。

调拨在同一事务里对调出仓扣、调入仓加，没有单独的在途仓。盘点盈亏由前端计算：`src/views/erp/stock/check/components/StockCheckItemForm.vue` 里 `count = actualCount - stockCount`，正数盘盈、负数盘亏。实体注释写成账面减实盘，和页面、审核分支的正负号相反；服务端不重算，以请求里的 `count` 为准。

付款单、收款单在 `service/finance/`，审核只改收付状态并回写入库单 `payment_price`、出库单 `receipt_price`。有收款或付款的出入库单不能反审核。它们不改 `erp_stock`。本阶段菜单停用。

## 开箱基线对照

| 能力 | 开箱已经有 | 开箱没有 |
| --- | --- | --- |
| 主数据 | 产品、分类、单位、条码、规格、保质期天数、采购价/销售价/最低价；供应商；客户；仓库；结算账户 | 批次主数据、序列号、多单位换算、SKU |
| 采购 | 采购订单 → 审核 → 采购入库 → 审核后加库存；入库数量回写订单；超过订单数量会拒绝；采购退货代码在 | 采购订单不产生在途；没有部分收货后的「关闭剩余」状态；订单只有未审核/已审核 |
| 销售 | 销售订单 → 审核 → 销售出库 → 审核后减库存；出库数量回写订单；销售退货代码在 | 销售订单不预占；审核订单不锁库存 |
| 其它库存单 | 其它入、其它出、调拨（审核时两边同时记账）、盘点 | 调拨在途；分步收货 |
| 审核 | 状态 10/20；`updateByIdAndStatus` 避免重复审核；反审核写一条相反的台账 | 多级审批、驳回、工作流。`ErpAuditStatus` 自己写了这是以后的事 |
| 库存账 | `erp_stock.count` 按产品+仓库；`erp_stock_record` 记每一笔 | `on_hand` / `reserved` / `in_transit` / `available` 四套数。现在的 `count` 就是唯一结存，审核通过才加减 |
| 负库存 | 默认不允许。Java 预检查加 SQL `count >= 扣减量` | 开关仍是常量，不是配置项 |
| 收付 | 入库付款、出库收款，金额不能超过单据总额 | 不是存货核算，不生成成本凭证，没有期间关账 |
| 并发 | 扣减用条件更新；单据状态用旧状态比较更新 | 结存行没有版本号。两笔都成功时，台账 `total_count` 可能按更新前的内存值来写。第一次插入没有唯一约束，同一产品+仓库可能插出两行 |

## 订单行今天怎么绑定仓库

采购订单项 `ErpPurchaseOrderItemDO` / 表 `erp_purchase_order_items` 的字段是：`order_id`、`product_id`、`product_unit_id`、`product_price`、`count`、`total_price`、`tax_percent`、`tax_price`、`remark`、`in_count`、`return_count`。没有 `warehouse_id`。

销售订单项 `ErpSaleOrderItemDO` / 表 `erp_sale_order_items` 同样没有 `warehouse_id`，进度字段是 `out_count`、`return_count`。

前端订单页也没有仓库控件：

- `yudao-ui-admin-vue3/src/views/erp/purchase/order/components/PurchaseOrderItemForm.vue`
- `yudao-ui-admin-vue3/src/views/erp/sale/order/components/SaleOrderItemForm.vue`

仓库出现在后续库存单据的明细上，并且一行一个仓库：

- 采购入库 `erp_purchase_in_items.warehouse_id`，页面 `purchase/in/components/PurchaseInItemForm.vue`
- 销售出库 `erp_sale_out_items.warehouse_id`，页面 `sale/out/components/SaleOutItemForm.vue`

入库/出库明细用 `order_item_id` 指回订单行，用自己的 `warehouse_id` 决定改哪一行 `erp_stock`。服务端按 `order_item_id` 汇总数量，不要求同一个订单行始终进同一个仓库。所以一条订单行可以拆到多个仓库的入库单或出库单上。

因此：现在的订单行不能挂「预占」或「在途」。这两笔量都要落到 `erp_stock` 的产品+仓库行上，而订单行还不知道仓库。

Phase 1 最小改法（本轮不建表、不改 DO）：

在 `erp_sale_order_items` 和 `erp_purchase_order_items` 上各加一列 `warehouse_id`。一条订单行固定一个仓库；要拆仓库就再加一行相同产品。这和现在入库/出库行「一行一个仓库」的编辑方式一致，也避免再造一张分配表。

预占和在途仍然记在 `erp_stock`（见下一节），不记在订单行上。订单行只提供：哪个仓库、还剩多少。

- 销售订单审核：该行 `count - out_count` 增加对应仓库的 `reserved_count`。
- 销售出库审核：减少 `reserved_count`，并减少现存量。
- 采购订单审核：该行 `count - in_count` 增加 `in_transit_count`。
- 采购入库审核：减少 `in_transit_count`，并增加现存量。

历史订单没有仓库，新列先允许空；空仓库的旧行不参与预占/在途。新单在 `PurchaseOrderItemForm.vue`、`SaleOrderItemForm.vue` 上把仓库做成必填，控件可以复用入库/出库表单里已有的仓库下拉。

如果必须保留「一行订单、多个仓库」，最小的另表是 `(order_item_id, warehouse_id, qty)`，而不是在订单头上放一个仓库。当前页面没有这种子表，所以不作为默认建议。

## 建议（只建议，不实现）

### 扩展 `erp_stock`，不新建 `stock_balance`

`erp_stock` 的粒度已经是产品 + 仓库，Phase 1 的现存量、预占、在途、可用也是这个粒度。写入只有 `ErpStockMapper.updateCountIncrement` 和 `ErpStockServiceImpl.updateStockCountIncrement`。库存查询页、`StockApi.getStock2` 都读这张表。

另建 `stock_balance` 会和 `erp_stock.count` 各记一份结存，现有查询和条件更新都要改道，两行还可能对不上。

Phase 1 在 `erp_stock` 上加列即可：

- `count` 继续当现存量（on_hand）。列名先留着，这样现有台账和页面的 `stock.count` 不用一起改名。
- 新增 `reserved_count`、`in_transit_count`，默认 0。
- 可用量不落库：`available = count - reserved_count`。在途还没入库，不能卖，也不从现存量里减。
- 把现在的 `count >= 扣减量` 扩成按可用量做条件更新。
- 补上 `(product_id, warehouse_id, tenant_id, deleted)` 一类的唯一约束，避免第一笔并发插入打出两行。这是 Phase 1 的事；本轮的建表脚本故意没加唯一约束，和实体上没有唯一索引一致。
- `createStockRecord` 在更新之后再读结存，再写 `total_count`。现在用更新前的内存值，两笔并发都成功时台账会偏。

`erp_stock_record` 继续做流水。Phase 1 若要解释预占/在途，再给流水加变动类型即可，不必先拆一张余额表。

### Phase 3 默认成本：移动加权平均，不用批次成本

现在没有批次表，结存也不是「产品 + 仓库 + 批次」。批次成本要先有批次身份，那会把库存粒度改掉，和 Phase 1 的数量模型缠在一起。

移动加权平均能放在现有这一行上：`erp_stock` 增加一个 `unit_cost`。采购入库审核时用该行入库单价做加权：

`(原数量 × 原单位成本 + 入库数量 × 入库单价) / (原数量 + 入库数量)`

反审核用当时的入库单价把数量和成本倒回去。销售出库按当时的平均成本发出，不改变平均单价。单据上的 `product_price` 仍是成交价，和库存成本分开。

数量减到 0 之后，下一次入库再重设单位成本。这条规则留到 Phase 3，本轮不写。

jshERP 同时有批次/序列号和移动平均开关，只能说明那套产品两条路都做过，不能据此把本仓库的 Phase 3 定成批次成本。这里在出现批次之前，默认就是仓库级移动平均。以后若加批次，成本下沉到批次行，仓库平均成本改成汇总。

## Phase 1 入口（仍不实现）

Phase 1 的范围仍是：`on_hand` / `reserved` / `in_transit` / `available`，销售预占，采购在途，按可用量检查，以及条件更新。顺序建议：

1. 订单行加 `warehouse_id`（上一节）。没有这一列，预占和在途不知道改哪一行库存。
2. 扩展 `erp_stock`：`reserved_count`、`in_transit_count`；`count` 视为 on_hand；可用量 = `count - reserved_count`。
3. 改 `ErpStockMapper.updateCountIncrement`：扣减时的 `WHERE` 用可用量；更新行数为 0 仍走 `STOCK_COUNT_NEGATIVE2`。同时补产品+仓库唯一约束。
4. 改 `ErpStockRecordServiceImpl.createStockRecord`：结存更新成功后再读 `total_count`。
5. 销售预占：`ErpSaleOrderServiceImpl.updateSaleOrderStatus`。现在这个方法在状态更新后就结束，不调用 `createStockRecord`。
6. 预占转出库：`ErpSaleOutServiceImpl.updateSaleOutStatus`。现在审核只按出库数量减 `count`。
7. 采购在途：`ErpPurchaseOrderServiceImpl.updatePurchaseOrderStatus`。现在同样只改状态。
8. 在途转现存量：`ErpPurchaseInServiceImpl.updatePurchaseInStatus`。现在审核只加 `count`（类型 70）。
9. 把采购「已审核才回写 in_count」和销售「保存出库单就回写 out_count」对齐之后，再做反审核。否则预占释放数量会对不齐。

退货、其它出入库、调拨、盘点仍走 `createStockRecord`，Phase 1 先不要改它们的业务含义。

## 前端页面路径（采购入库、销售出库）

菜单 `component` 与文件的对应由 `yudao-ui-admin-vue3/src/utils/routerHelper.ts` 的 `resolveViewModuleKey` 完成：`erp/purchase/in/index` → `src/views/erp/purchase/in/index.vue`。接口前缀是 `/admin-api` 加控制器路径。

采购入库：

| 用途 | 路径 |
| --- | --- |
| 列表页（菜单组件 `erp/purchase/in/index`，菜单 id 707） | `yudao-ui-admin-vue3/src/views/erp/purchase/in/index.vue` |
| 表单 | `yudao-ui-admin-vue3/src/views/erp/purchase/in/PurchaseInForm.vue` |
| 明细，含仓库下拉 | `yudao-ui-admin-vue3/src/views/erp/purchase/in/components/PurchaseInItemForm.vue` |
| 可付款列表 | `yudao-ui-admin-vue3/src/views/erp/purchase/in/components/PurchaseInPaymentEnableList.vue` |
| 前端 API | `yudao-ui-admin-vue3/src/api/erp/purchase/in/index.ts` 的 `PurchaseInApi.updatePurchaseInStatus` → `PUT /erp/purchase-in/update-status` |

销售出库：

| 用途 | 路径 |
| --- | --- |
| 列表页（菜单组件 `erp/sale/out/index`，菜单 id 686） | `yudao-ui-admin-vue3/src/views/erp/sale/out/index.vue` |
| 表单 | `yudao-ui-admin-vue3/src/views/erp/sale/out/SaleOutForm.vue` |
| 明细，含仓库下拉 | `yudao-ui-admin-vue3/src/views/erp/sale/out/components/SaleOutItemForm.vue` |
| 可收款列表 | `yudao-ui-admin-vue3/src/views/erp/sale/out/components/SaleOutReceiptEnableList.vue` |
| 前端 API | `yudao-ui-admin-vue3/src/api/erp/sale/out/index.ts` 的 `SaleOutApi.updateSaleOutStatus` → `PUT /erp/sale-out/update-status` |

这两张单都要从已审核订单带出，对应页面：

- `src/views/erp/purchase/order/index.vue`、`PurchaseOrderForm.vue`、`components/PurchaseOrderItemForm.vue`（无仓库）
- `src/views/erp/sale/order/index.vue`、`SaleOrderForm.vue`、`components/SaleOrderItemForm.vue`（无仓库）

看结果用：

- 产品库存 `src/views/erp/stock/stock/index.vue`，API `src/api/erp/stock/stock/index.ts`
- 出入库明细 `src/views/erp/stock/record/index.vue`，API `src/api/erp/stock/record/index.ts`

主数据页面：`src/views/erp/product/product/index.vue`、`product/category`、`product/unit`、`stock/warehouse`、`purchase/supplier`、`sale/customer`、`finance/account`。

## 开箱演示记录

下面这条链路是上游 `yudao-module-erp` 已有的，用来以后区分「原来就能走通」和「我们后加的预占/成本」。本轮没有改这些 Service。

准备：一个启用的产品、一个仓库、一个供应商、一个客户、一个结算账户。数量用 10。

1. 采购订单，状态 10。审核到 20。`erp_stock` 不变。
2. 采购入库，选该订单，明细仓库选这个仓库，数量 10，状态 10。此时库存仍不变。订单上的占用校验会把这张未审核入库算进「不能超过订单数量」，已审核入库数量 `in_count` 仍是 0。
3. 审核采购入库到 20。`erp_stock.count` 增加 10。`erp_stock_record` 新增一行，`biz_type = 70`，`count = 10`。订单 `in_count` 变为 10。
4. 销售订单，数量 10，审核到 20。库存仍是 10，没有预占。
5. 销售出库，选该订单和同一仓库，数量 10。保存后订单 `out_count` 已是 10（含未审核出库），库存仍是 10。
6. 审核销售出库到 20。`erp_stock.count` 变为 0。台账 `biz_type = 50`，`count = -10`。
7. 反审核销售出库回到 10。库存加回，台账类型 51。反审核采购入库同理，类型 71；若入库单已有付款，反审核会被拒绝。

同一仓库、库存只够一笔时，两张销售出库同时审核：Java 里两边都可能看到够扣，SQL `count >= 扣减量` 只会让一行更新成功。另一行 `updateCountIncrement` 返回 0，抛 `STOCK_COUNT_NEGATIVE2`，整单事务回滚，状态留在未审核。失败点在审核出库，不在保存销售订单。订单审核今天不会挡住超卖。

自动化锁的是上述 Java 规则，不是整单接口：`yudao-module-erp/src/test/java/cn/iocoder/yudao/module/erp/service/stock/ErpStockServiceImplTest.java`。它覆盖入库方向的从 0 增加、出库成功、账面不足时更新前就失败、以及条件更新返回 0 时的超卖失败。运行：

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
mvn -pl yudao-module-erp -am test -Dtest=ErpStockServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false
```

手工走界面时用上一节的页面，顺序与上面 1–7 相同。并发超卖需要两个已保存、未审核、数量都等于当前库存的销售出库单，同时点审核；单线程再审一次会在 Java 预检查就得到 `STOCK_COUNT_NEGATIVE`。

## 和 jshERP 的差距（只作业务参照）

对照的是公开仓库 jishenghua/jshERP 的业务形状，不抄代码，也不把它的迭代顺序当成这里的 Phase 1。

- 两边都有「按仓库的当前数量」：jshERP 是物料+仓库的当前库存；这里是 `erp_stock.count`。
- jshERP 的出入库明细带批次号、序列号开关；这里的产品和 `erp_stock` 都没有批次、序列号。产品上的 `expiry_day` 只是一个天数，不参与库存分层。
- jshERP 的库存查询有移动平均价开关。这里的产品价和单据价是成交价，`erp_stock` 上没有单位成本，也没有期间关账。
- jshERP 公开 issue 里有过「销售出库数量大于库存仍可审核」。这里在 `NEGATIVE_STOCK_COUNT_ENABLE = false` 时，审核出库会被条件更新挡住。两边都没有订单级预占。

所以 Phase 1 仍是上一节的数量模型，而不是把 jshERP 的单据明细模型搬过来。

## 本环境实测

- 编译与单测使用的 JDK：OpenJDK `17.0.21.1`（`/usr/lib/jvm/java-17-openjdk-amd64`）。机器上默认 `java` 仍可能是 21，启动后端时要显式设置 `JAVA_HOME`。
- Maven：3.8.7。
- MySQL：`8.0.46`。已创建库 `ruoyi-vue-pro`，并增加 `root@127.0.0.1` / `123456`，与 `application-local.yaml` 一致。`systemctl` 在这台机器上会被 `policy-rc.d` 拒绝，需要直接起 `mysqld`。
- Redis：`7.0.15`，`127.0.0.1:6379`，`PING` 得到 `PONG`。
- 三份 SQL 已导入。`erp_%` 表 33 张。`system_menu` 里 `parent_id = 0` 且 `status = 0` 的一级菜单只剩 id 1（系统管理）和 id 597（ERP 系统）。
- 前端依赖和 `pnpm dev` 本轮没有装完，所以没有在浏览器里点到入库/出库页面。页面路径以上一节的源码为准。
- JDK 17 下 `mvn -pl yudao-module-erp -am test -Dtest=ErpStockServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false` 已通过：`Tests run: 4, Failures: 0, Errors: 0`。这只锁住库存数量的 Java 规则，没有打到 MySQL。
- `mvn -pl yudao-server -am -DskipTests package` 成功。`java -jar yudao-server/target/yudao-server.jar` 在 JDK 17 上启动，日志为 `Tomcat started on port 48080`，`Started YudaoServerApplication in 11.943 seconds`。
- `GET /v3/api-docs/erp` 返回 171 条路径，其中包括 `/admin-api/erp/purchase-in/update-status` 和 `/admin-api/erp/sale-out/update-status`。未登录访问采购入库分页得到 `{"code":401,"msg":"账号未登录"}`，说明安全链已起来。没有在浏览器里登录，因为本轮没有执行 `pnpm install`。
- OpenAPI 全量文档里唯一带 `wms` 的路径是 `/admin-api/wms/**`，operationId 为 `wms404`，属于上游 `default-controller` 对未启用模块的占位，不是 WMS 业务接口。
