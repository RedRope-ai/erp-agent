package cn.iocoder.yudao.module.erp.service.purchase;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierProductMapper;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 新建供应商排序：空表为 1，已有记录为 max+1；传入排序不覆盖。
 */
public class ErpSupplierServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpSupplierServiceImpl supplierService;

    @Mock
    private ErpSupplierMapper supplierMapper;
    @Mock
    private ErpSupplierProductMapper supplierProductMapper;

    @Test
    public void testGetNextSort_empty() {
        when(supplierMapper.selectMaxSort()).thenReturn(0);

        assertEquals(1, supplierService.getNextSort());
    }

    @Test
    public void testGetNextSort_maxPlusOne() {
        when(supplierMapper.selectMaxSort()).thenReturn(8);

        assertEquals(9, supplierService.getNextSort());
    }

    @Test
    public void testCreateSupplier_fillsSortWhenNull() {
        when(supplierMapper.selectMaxSort()).thenReturn(8);
        when(supplierMapper.insert(any(ErpSupplierDO.class))).thenAnswer(invocation -> {
            ErpSupplierDO supplier = invocation.getArgument(0);
            assertEquals(9, supplier.getSort());
            supplier.setId(1L);
            return 1;
        });

        ErpSupplierSaveReqVO reqVO = new ErpSupplierSaveReqVO();
        reqVO.setName("新供应商");
        Long id = supplierService.createSupplier(reqVO);

        assertEquals(1L, id);
    }

    @Test
    public void testCreateSupplier_keepsGivenSort() {
        when(supplierMapper.insert(any(ErpSupplierDO.class))).thenAnswer(invocation -> {
            ErpSupplierDO supplier = invocation.getArgument(0);
            assertEquals(2, supplier.getSort());
            supplier.setId(1L);
            return 1;
        });

        ErpSupplierSaveReqVO reqVO = new ErpSupplierSaveReqVO();
        reqVO.setName("新供应商");
        reqVO.setSort(2);
        supplierService.createSupplier(reqVO);

        verify(supplierMapper, never()).selectMaxSort();
    }

}
