package dao;

import db.DBConnection;
import model.AppUser;
import model.PurchaseInvoice;
import model.PurchaseInvoiceItem;
import model.SalesInvoice;
import model.SalesInvoiceItem;
import model.SalesPayment;
import model.WarehouseTransfer;
import model.WarehouseTransferItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import ui.PasswordUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs against a disposable MySQL database loaded with the schema and sample data.
 * These tests write to the database, so they only run when SAFAD_TEST_DB is "true".
 */
@EnabledIfEnvironmentVariable(named = "SAFAD_TEST_DB", matches = "true")
class DatabaseWorkflowTest {

    private static final int PRODUCT = 2;
    private static final int RAMALLAH = 1;
    private static final int NABLUS = 2;
    private static final int MISSING_PRODUCT = 999_999;
    private static final BigDecimal PRICE = new BigDecimal("10.00");
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 21);

    private final InventoryDAO inventory = new InventoryDAO();
    private final PurchaseInvoiceDAO purchases = new PurchaseInvoiceDAO();
    private final SalesInvoiceDAO sales = new SalesInvoiceDAO();
    private final SalesPaymentDAO payments = new SalesPaymentDAO();
    private final WarehouseTransferDAO transfers = new WarehouseTransferDAO();

    private int stock;

    @BeforeEach
    void readStock() {
        stock = stockIn(RAMALLAH);
        assertTrue(stock >= 5, "The sample data should give product 2 at least five units");
    }

    @Test
    void demoLoginMatchesTheStoredHash() {
        AppUser user = new AppUserDAO().getActiveUserByUsername("demo");

        assertNotNull(user);
        assertTrue(PasswordUtil.passwordMatches("safad-demo", user.getPasswordSalt(), user.getPasswordHash()));
        assertNull(new AppUserDAO().getActiveUserByUsername("' OR '1'='1"));
    }

    @Test
    void purchaseAddsStockAndDeletingItRestoresStock() throws Exception {
        assertTrue(purchases.createPurchaseInvoice(purchase(new PurchaseInvoiceItem(PRODUCT, PRICE, 3))));
        assertEquals(stock + 3, stockIn(RAMALLAH));

        int id = newestId("PurchaseInvoice", "purchase_invoice_id");
        assertEquals(new BigDecimal("30.00"), purchases.getPurchaseInvoiceById(id).getAmount());

        assertTrue(purchases.deletePurchaseInvoice(id));
        assertEquals(stock, stockIn(RAMALLAH));
    }

    @Test
    void failedPurchaseRollsBackEveryLine() throws Exception {
        int invoices = rowsIn("PurchaseInvoice");

        assertFalse(purchases.createPurchaseInvoice(purchase(
                new PurchaseInvoiceItem(PRODUCT, PRICE, 3),
                new PurchaseInvoiceItem(MISSING_PRODUCT, PRICE, 1))));

        assertEquals(stock, stockIn(RAMALLAH));
        assertEquals(invoices, rowsIn("PurchaseInvoice"));
    }

    @Test
    void saleTakesStockAndTracksPayments() throws Exception {
        assertTrue(sales.createSalesInvoice(sale(4, new BigDecimal("15.00"))));
        assertEquals(stock - 4, stockIn(RAMALLAH));

        int id = newestId("SalesInvoice", "sales_invoice_id");
        assertEquals(new BigDecimal("40.00"), sales.getSalesInvoiceById(id).getAmount());

        assertTrue(payments.addPayment(new SalesPayment(id, TODAY, new BigDecimal("25.00"), "Card")));
        assertEquals(new BigDecimal("40.00"), sales.getSalesInvoiceById(id).getPayment());

        assertTrue(sales.deleteSalesInvoice(id));
        assertEquals(stock, stockIn(RAMALLAH));
        assertTrue(payments.getPaymentsForInvoice(id).isEmpty());
    }

    @Test
    void saleAboveAvailableStockIsRejected() throws Exception {
        int invoices = rowsIn("SalesInvoice");

        assertFalse(sales.createSalesInvoice(sale(stock + 1, BigDecimal.ZERO)));

        assertEquals(stock, stockIn(RAMALLAH));
        assertEquals(invoices, rowsIn("SalesInvoice"));
    }

    @Test
    void transferMovesStockWithoutChangingTheTotal() {
        int nablus = stockIn(NABLUS);

        assertTrue(transfers.createTransfer(transfer(RAMALLAH, NABLUS, 2)));
        assertEquals(stock - 2, stockIn(RAMALLAH));
        assertEquals(nablus + 2, stockIn(NABLUS));

        assertTrue(transfers.createTransfer(transfer(NABLUS, RAMALLAH, 2)));
        assertEquals(stock, stockIn(RAMALLAH));
        assertEquals(nablus, stockIn(NABLUS));
    }

    @Test
    void everyPurchaseAndStockReportReturnsSampleData() {
        PurchaseReportDAO reports = new PurchaseReportDAO();
        LocalDate from = LocalDate.of(2020, 1, 1);
        LocalDate to = LocalDate.of(2030, 1, 1);
        PurchaseInvoice invoice = purchases.getAllPurchaseInvoices().get(0);

        List.of(
                reports.getProductsWithCategoryAndBrand(),
                reports.getProductsInWarehouse(RAMALLAH),
                reports.getSuppliersForProduct(PRODUCT),
                reports.getCheapestSupplierForEachProduct(),
                reports.getPurchaseInvoicesBySupplierAndDate(invoice.getSupplierId(), from, to),
                reports.getPurchaseInvoiceDetails(invoice.getPurchaseInvoiceId()),
                reports.getTotalQuantityPurchasedPerProduct(),
                reports.getTotalPurchaseAmountPerProduct(),
                reports.getCurrentStockByWarehouse(),
                reports.getTotalPurchaseAmountPerSupplier(),
                reports.getTotalPurchaseAmountPerSupplierBetweenDates(from, to),
                reports.getPurchaseAmountByMonth(),
                reports.getHighestDemandAndSupplyProducts(),
                reports.getAverageSellingPriceAndProfitPerProduct(),
                reports.getProfitPerProduct()
        ).forEach(report -> assertFalse(report.getRows().isEmpty()));
        assertNotNull(reports.getLowStockProducts(RAMALLAH));
    }

    @Test
    void everySalesReportReturnsSampleData() {
        SalesReportDAO reports = new SalesReportDAO();
        Date from = Date.valueOf("2020-01-01");
        Date to = Date.valueOf("2030-01-01");

        List.of(
                reports.getTotalSalesBetweenDates(from, to),
                reports.getSalesInvoicesBetweenDates(from, to),
                reports.getMonthlySales(2026),
                reports.getTopCustomers(from, to),
                reports.getMostSoldProducts(from, to),
                reports.getSalesByWarehouse(from, to),
                reports.getSalesInvoicesByWarehouse(from, to),
                reports.getSalesByClientType(from, to),
                reports.getMostSoldCategories(from, to),
                reports.getSalesByClientCity(from, to)
        ).forEach(rows -> assertFalse(rows.isEmpty()));
        assertNotNull(reports.getValidWarrantyItems());
    }

    private PurchaseInvoice purchase(PurchaseInvoiceItem... items) {
        return new PurchaseInvoice(TODAY, null, BigDecimal.ZERO, "Cash", null, 1, RAMALLAH, List.of(items));
    }

    private SalesInvoice sale(int quantity, BigDecimal payment) {
        return new SalesInvoice(TODAY, payment, "Cash", null, 1, RAMALLAH,
                List.of(new SalesInvoiceItem(PRODUCT, PRICE, quantity, null)));
    }

    private WarehouseTransfer transfer(int from, int to, int quantity) {
        return new WarehouseTransfer(TODAY, from, to, List.of(new WarehouseTransferItem(PRODUCT, quantity)));
    }

    private int stockIn(int warehouse) {
        return inventory.getAvailableStock(PRODUCT, warehouse);
    }

    private int newestId(String table, String column) throws Exception {
        return number("SELECT MAX(" + column + ") FROM " + table);
    }

    private int rowsIn(String table) throws Exception {
        return number("SELECT COUNT(*) FROM " + table);
    }

    private int number(String sql) throws Exception {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }
}
