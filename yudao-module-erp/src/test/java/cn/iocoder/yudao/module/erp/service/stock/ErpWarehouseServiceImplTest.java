package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.warehouse.ErpWarehouseSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpWarehouseMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.WAREHOUSE_DROPSHIP_CANNOT_DEFAULT;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.WAREHOUSE_DROPSHIP_EXISTS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    @Test
    public void testCreateWarehouse_dropshipForcesNotDefault() {
        when(warehouseMapper.selectDropshipWarehouse()).thenReturn(null);
        when(warehouseMapper.insert(any(ErpWarehouseDO.class))).thenAnswer(invocation -> {
            ErpWarehouseDO warehouse = invocation.getArgument(0);
            warehouse.setId(101L);
            return 1;
        });

        ErpWarehouseSaveReqVO reqVO = new ErpWarehouseSaveReqVO();
        reqVO.setName("直发仓");
        reqVO.setSort(99L);
        reqVO.setDropshipFlag(true);
        warehouseService.createWarehouse(reqVO);

        ArgumentCaptor<ErpWarehouseDO> captor = ArgumentCaptor.forClass(ErpWarehouseDO.class);
        verify(warehouseMapper).insert(captor.capture());
        assertFalse(captor.getValue().getDefaultStatus());
        assertEquals(Boolean.TRUE, captor.getValue().getDropshipFlag());
    }

    @Test
    public void testCreateWarehouse_dropshipDuplicate() {
        ErpWarehouseDO exist = new ErpWarehouseDO();
        exist.setId(101L);
        exist.setDropshipFlag(true);
        when(warehouseMapper.selectDropshipWarehouse()).thenReturn(exist);

        ErpWarehouseSaveReqVO reqVO = new ErpWarehouseSaveReqVO();
        reqVO.setName("直发仓2");
        reqVO.setSort(100L);
        reqVO.setDropshipFlag(true);
        assertServiceException(() -> warehouseService.createWarehouse(reqVO), WAREHOUSE_DROPSHIP_EXISTS);
        verify(warehouseMapper, never()).insert(any(ErpWarehouseDO.class));
    }

    @Test
    public void testUpdateWarehouseDefaultStatus_dropshipRejected() {
        ErpWarehouseDO warehouse = new ErpWarehouseDO();
        warehouse.setId(101L);
        warehouse.setDropshipFlag(true);
        when(warehouseMapper.selectById(101L)).thenReturn(warehouse);

        assertServiceException(() -> warehouseService.updateWarehouseDefaultStatus(101L, true),
                WAREHOUSE_DROPSHIP_CANNOT_DEFAULT);
        verify(warehouseMapper, never()).updateById(any(ErpWarehouseDO.class));
    }

}
