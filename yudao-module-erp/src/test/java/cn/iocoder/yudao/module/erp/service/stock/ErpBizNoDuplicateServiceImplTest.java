package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * {@link ErpBizNoDuplicateServiceImpl} 的单元测试类
 */
public class ErpBizNoDuplicateServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpBizNoDuplicateServiceImpl bizNoDuplicateService;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    public void clearTenant() {
        TenantContextHolder.clear();
    }

    @Test
    public void testReleaseDeletedNo_renamesZombieInSameTenant() {
        TenantContextHolder.setTenantId(1L);

        bizNoDuplicateService.releaseDeletedNo(ErpBizNoDuplicateService.PURCHASE_ORDER,
                "CGDD20261209000003", 12L);

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).update(sqlCaptor.capture(), eq("CGDD20261209000003"), eq(12L), eq(1L));
        String sql = sqlCaptor.getValue();
        assertTrue(sql.contains("erp_purchase_order"));
        assertTrue(sql.contains("CONCAT(no, '#', id)"));
        assertTrue(sql.contains("deleted = 1"));
        assertTrue(sql.contains("id <> ?"));
        assertTrue(sql.contains("tenant_id = ?"));
    }

    @Test
    public void testReleaseDeletedNo_skipBlankNo() {
        bizNoDuplicateService.releaseDeletedNo(ErpBizNoDuplicateService.PURCHASE_ORDER, " ", 12L);
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    public void testReleaseDeletedNo_rejectUnknownTable() {
        assertThrows(IllegalArgumentException.class,
                () -> bizNoDuplicateService.releaseDeletedNo("erp_product", "X", 1L));
        verifyNoInteractions(jdbcTemplate);
    }

}
