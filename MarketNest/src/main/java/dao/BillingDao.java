package dao;

import database.DatabaseConnection;
import model.BillingDetails;
import model.BillingDetails.Address;
import model.BillingDetails.Payment;
import java.sql.*;
import java.util.Locale;
import javax.servlet.ServletContext;

/** Customer billing uses the same users row as the admin dashboard. */
public class BillingDao {
    private final ServletContext context;
    public BillingDao(ServletContext context) { this.context = context; }
    public BillingDetails find(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(context)) { return read(c,id); }
    }
    private BillingDetails read(Connection c,int id) throws SQLException {
        BillingDetails d=new BillingDetails();
        try (PreparedStatement s=c.prepareStatement("SELECT * FROM users WHERE user_id=? AND active=1 AND role='CUSTOMER'")) {
            s.setInt(1,id);
            try(ResultSet r=s.executeQuery()) {
                if(!r.next()) return d;
                d.shipping=address(r,"shipping"); d.billing=address(r,"billing");
                String last=r.getString("card_last4"), expiry=r.getString("card_expiry");
                if (("4242".equals(last)||"0002".equals(last)) && expiry!=null && expiry.matches("[0-9]{2}/[0-9]{2}")) {
                    Payment p=new Payment(); p.cardholderName=r.getString("card_holder"); p.lastFour=last;
                    p.testToken="4242".equals(last)?"TEST_APPROVE":"TEST_DECLINE";
                    p.expiryMonth=Integer.parseInt(expiry.substring(0,2)); p.expiryYear=2000+Integer.parseInt(expiry.substring(3)); d.payment=p;
                }
            }
        }
        return d;
    }
    private static Address address(ResultSet r,String prefix) throws SQLException {
        Address a=new Address(); a.street=r.getString(prefix+"_street"); a.city=r.getString(prefix+"_city");
        a.province=r.getString(prefix+"_province"); a.country=r.getString(prefix+"_country"); a.postalCode=r.getString(prefix+"_zip");
        return a;
    }
    public BillingDetails save(int id,BillingDetails details) throws SQLException {
        try(Connection c=DatabaseConnection.getConnection(context)) {
            c.setAutoCommit(false);
            try { saveWithinTransaction(c,id,details); BillingDetails saved=read(c,id); c.commit(); return saved; }
            catch(SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    void saveWithinTransaction(Connection c,int id,BillingDetails d) throws SQLException {
        if(d==null || !d.valid()) throw new IllegalArgumentException("Invalid billing details");
        String sql="UPDATE users SET shipping_street=?,shipping_city=?,shipping_province=?,shipping_country=?,shipping_zip=?,billing_street=?,billing_city=?,billing_province=?,billing_country=?,billing_zip=?,card_holder=?,card_last4=?,card_expiry=? WHERE user_id=? AND active=1 AND role='CUSTOMER'";
        try(PreparedStatement s=c.prepareStatement(sql)) {
            bind(s,1,d.shipping); bind(s,6,d.billing);
            Payment p=d.payment; s.setString(11,p.cardholderName.trim()); s.setString(12,p.derivedLastFour());
            s.setString(13,String.format(Locale.ROOT,"%02d/%02d",p.expiryMonth,p.expiryYear%100)); s.setInt(14,id);
            if(s.executeUpdate()!=1) throw new SQLException("Customer not found or inactive");
        }
    }
    private static void bind(PreparedStatement s,int i,Address a) throws SQLException {
        s.setString(i,a.street.trim()); s.setString(i+1,a.city.trim()); s.setString(i+2,a.province.trim()); s.setString(i+3,a.country.trim()); s.setString(i+4,a.postalCode.trim());
    }
}
