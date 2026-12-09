package cn.iocoder.yudao.module.erp.service.stock;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.util.Set;

/**
 * 用 JDBC 改已删除行，避开 MyBatis-Plus 逻辑删除拦截（否则看不到 deleted=1）。
 */
@Service
public class ErpBizNoDuplicateServiceImpl implements ErpBizNoDuplicateService {

    private static final Set<String> ALLOWED_TABLES = Set.of(
            PURCHASE_ORDER, PURCHASE_IN, PURCHASE_RETURN,
            SALE_ORDER, SALE_OUT, SALE_RETURN,
            STOCK_IN, STOCK_OUT, STOCK_MOVE, STOCK_CHECK,
            FINANCE_PAYMENT, FINANCE_RECEIPT);

    @Resource
    private DataSource dataSource;

    /** 单测可注入；运行时从 DataSource 懒创建，避免动态数据源下没有 JdbcTemplate Bean。 */
    JdbcTemplate jdbcTemplate;

    @Override
    public void releaseDeletedNo(String table, String no, Long keepId) {
        if (StrUtil.isBlank(no) || keepId == null) {
            return;
        }
        if (!ALLOWED_TABLES.contains(table)) {
            throw new IllegalArgumentException("不支持的单据表: " + table);
        }
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId != null) {
            jdbc().update(
                    "UPDATE " + table + " SET no = CONCAT(no, '#', id) WHERE no = ? AND deleted = 1 AND id <> ? AND tenant_id = ?",
                    no, keepId, tenantId);
            return;
        }
        jdbc().update(
                "UPDATE " + table + " SET no = CONCAT(no, '#', id) WHERE no = ? AND deleted = 1 AND id <> ?",
                no, keepId);
    }

    private JdbcTemplate jdbc() {
        if (jdbcTemplate == null) {
            jdbcTemplate = new JdbcTemplate(dataSource);
        }
        return jdbcTemplate;
    }

}
