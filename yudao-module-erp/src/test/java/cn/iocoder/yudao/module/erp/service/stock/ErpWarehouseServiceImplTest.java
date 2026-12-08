package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.warehouse.ErpWarehouseSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpWarehouseMapper;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 新建仓库排序：空表为 1，已有记录为 max+1；传入排序不覆盖。
 */
public class ErpWarehouseServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpWarehouseServiceImpl warehouseService;

    @Mock
    private ErpWarehouseMapper warehouseMapper;

    @Test
    public void testGetNextSort_empty() {
        when(warehouseMapper.selectMaxSort()).thenReturn(0L);

        assertEquals(1L, warehouseService.getNextSort());
    }

    @Test
    public void testGetNextSort_maxPlusOne() {
        when(warehouseMapper.selectMaxSort()).thenReturn(2L);

        assertEquals(3L, warehouseService.getNextSort());
    }

    @Test
    public void testCreateWarehouse_fillsSortWhenNull() {
        when(warehouseMapper.selectMaxSort()).thenReturn(2L);
        when(warehouseMapper.insert(any(ErpWarehouseDO.class))).thenAnswer(invocation -> {
            ErpWarehouseDO warehouse = invocation.getArgument(0);
            assertEquals(3L, warehouse.getSort());
            warehouse.setId(1L);
            return 1;
        });

        ErpWarehouseSaveReqVO reqVO = new ErpWarehouseSaveReqVO();
        reqVO.setName("新仓库");
        Long id = warehouseService.createWarehouse(reqVO);

        assertEquals(1L, id);
    }

    @Test
    public void testCreateWarehouse_keepsGivenSort() {
        when(warehouseMapper.insert(any(ErpWarehouseDO.class))).thenAnswer(invocation -> {
            ErpWarehouseDO warehouse = invocation.getArgument(0);
            assertEquals(1L, warehouse.getSort());
            warehouse.setId(1L);
            return 1;
        });

        ErpWarehouseSaveReqVO reqVO = new ErpWarehouseSaveReqVO();
        reqVO.setName("新仓库");
        reqVO.setSort(1L);
        warehouseService.createWarehouse(reqVO);

        verify(warehouseMapper, never()).selectMaxSort();
    }

}
