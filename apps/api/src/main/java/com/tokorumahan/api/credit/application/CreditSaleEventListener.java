package com.tokorumahan.api.credit.application;

import com.tokorumahan.api.sales.SaleCancelledEvent;
import com.tokorumahan.api.sales.SaleCompletedEvent;
import com.tokorumahan.api.sales.SaleCorrectedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Listener sinkron dalam transaksi atomik yang sama (CON-03) untuk membentuk, membatalkan,
 * atau mengoreksi piutang bon dari event penjualan SAL tanpa siklus modul.
 */
@Component
public class CreditSaleEventListener {

    private final CreditService creditService;

    public CreditSaleEventListener(CreditService creditService) {
        this.creditService = creditService;
    }

    @EventListener
    public void onSaleCompleted(SaleCompletedEvent event) {
        creditService.handleSaleCompleted(event);
    }

    @EventListener
    public void onSaleCancelled(SaleCancelledEvent event) {
        creditService.handleSaleCancelled(event);
    }

    @EventListener
    public void onSaleCorrected(SaleCorrectedEvent event) {
        creditService.handleSaleCorrected(event);
    }
}
