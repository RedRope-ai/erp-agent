package cn.iocoder.yudao.module.erp.service.purchase;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierProductDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierProductMapper;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    @Test
    public void testGetEnabledSuppliersByProductId_emptyWhenNoRelation() {
        when(supplierProductMapper.selectListByProductId(4210L)).thenReturn(Collections.emptyList());

        assertTrue(supplierService.getEnabledSuppliersByProductId(4210L).isEmpty());
        verify(supplierMapper, never()).selectByIds(any());
    }

    @Test
    public void testGetEnabledSuppliersByProductId_filtersDisabled() {
        when(supplierProductMapper.selectListByProductId(4210L)).thenReturn(List.of(
                new ErpSupplierProductDO().setSupplierId(2204L).setProductId(4210L),
                new ErpSupplierProductDO().setSupplierId(2001L).setProductId(4210L)));
        when(supplierMapper.selectByIds(any())).thenReturn(List.of(
                new ErpSupplierDO().setId(2204L).setName("台州户外用品厂").setStatus(0).setSort(1),
                new ErpSupplierDO().setId(2001L).setName("食品厂").setStatus(1).setSort(2)));

        List<ErpSupplierDO> list = supplierService.getEnabledSuppliersByProductId(4210L);
        assertEquals(1, list.size());
        assertEquals(2204L, list.get(0).getId());
    }

}
