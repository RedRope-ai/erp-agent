package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.product.ErpProductRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockWarningRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.mysql.product.ErpProductMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockMapper;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class ErpStockReportServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpStockReportServiceImpl stockReportService;

    @Mock
    private ErpProductMapper productMapper;
    @Mock
    private ErpStockMapper stockMapper;
    @Mock
    private ErpProductService productService;

    @Test
    public void testGetWarningList_onlyBelowMinStock() {
        when(productMapper.selectList(any())).thenReturn(List.of(
                new ErpProductDO().setId(1L).setName("惠普").setMinStock(new BigDecimal("10")),
                new ErpProductDO().setId(2L).setName("八宝粥").setMinStock(new BigDecimal("5"))));
        when(productService.getProductVOMap(any())).thenReturn(Map.of(
                1L, new ErpProductRespVO().setId(1L).setName("惠普").setUnitName("台"),
                2L, new ErpProductRespVO().setId(2L).setName("八宝粥").setUnitName("瓶")));
        when(stockMapper.selectSumByProductId(1L)).thenReturn(new BigDecimal("3"));
        when(stockMapper.selectSumByProductId(2L)).thenReturn(new BigDecimal("8"));
        when(stockMapper.selectList(any())).thenReturn(List.of(
                new ErpStockDO().setCount(new BigDecimal("3")).setReservedCount(BigDecimal.ZERO)));

        List<ErpStockWarningRespVO> list = stockReportService.getWarningList();

        assertEquals(1, list.size());
        assertEquals(1L, list.get(0).getProductId());
        assertEquals(new BigDecimal("7"), list.get(0).getShortage());
    }

}
