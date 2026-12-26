package com.tokorumahan.api.finance.application;

import com.tokorumahan.api.credit.ReceivablePaymentRecordedEvent;
import com.tokorumahan.api.purchasing.StockPurchasePaidEvent;
import com.tokorumahan.api.sales.SaleCancelledEvent;
import com.tokorumahan.api.sales.SaleCompletedEvent;
import com.tokorumahan.api.sales.SaleCorrectedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Listener sinkron dalam transaksi atomik yang sama (CON-03, CON-06) untuk membukukan
 * dampak kas dari penjualan tunai (SAL), pelunasan bon (CRD), dan pembayaran kulakan (PUR).
 */
@Component
public class FinanceEventListener {

    private final FinanceService financeService;

    public FinanceEventListener(FinanceService financeService) {
        this.financeService = financeService;
    }

    @EventListener
    public void onSaleCompleted(SaleCompletedEvent event) {
        financeService.handleSaleCompleted(event);
    }

    @EventListener
    public void onSaleCancelled(SaleCancelledEvent event) {
        financeService.handleSaleCancelled(event);
    }

    @EventListener
    public void onSaleCorrected(SaleCorrectedEvent event) {
        financeService.handleSaleCorrected(event);
    }

    @EventListener
    public void onReceivablePaymentRecorded(ReceivablePaymentRecordedEvent event) {
        financeService.handleReceivablePaymentRecorded(event);
    }

    @EventListener
    public void onStockPurchasePaid(StockPurchasePaidEvent event) {
        financeService.handleStockPurchasePaid(event);
    }
}
