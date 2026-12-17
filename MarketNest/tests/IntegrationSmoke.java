import java.lang.reflect.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import javax.servlet.*;
import dao.*;
import database.*;
import model.*;
import util.*;
public class IntegrationSmoke {
 static void check(boolean condition,String desc){if(!condition)throw new AssertionError(desc);System.out.println("PASS: "+desc);}
 static long value(ServletContext ctx,String sql)throws Exception{try(Connection c=DatabaseConnection.getConnection(ctx);Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
 static BillingDetails details(String token){BillingDetails b=new BillingDetails(); b.shipping=new BillingDetails.Address();b.shipping.street="Demo Street";b.shipping.city="Toronto";b.shipping.country="Canada";b.shipping.province="ON";b.shipping.postalCode="M1M 1M1";b.billing=b.shipping; b.payment=new BillingDetails.Payment();b.payment.cardholderName="Demo User";b.payment.testToken=token;b.payment.expiryMonth=12;b.payment.expiryYear=java.time.Year.now().getValue()+2;return b;}
 public static void main(String[] args)throws Exception{
  Path db=Paths.get(args[0]);System.setProperty("marketnest.db",db.toString()); System.setProperty("ADMIN_PASSWORD","LocalTestOnly123!");System.setProperty("SEED_DEMO_DATA",args.length>1?args[1]:"false");
  ServletContext ctx=(ServletContext)Proxy.newProxyInstance(IntegrationSmoke.class.getClassLoader(),new Class[]{ServletContext.class},(o,m,a)->{if(m.getName().equals("log")){System.out.println(Arrays.toString(a));return null;}throw new UnsupportedOperationException(m.getName());});
  new SchemaInitializer().contextInitialized(new ServletContextEvent(ctx));
  UserDaoImpl admin=new UserDaoImpl(ctx);CustomerDaoImpl cust=new CustomerDaoImpl(ctx);CustomerOrderDao orders=new CustomerOrderDao(ctx);OrderDaoImpl sales=new OrderDaoImpl(ctx);
  check(admin.authenticate("admin@marketnest.com","LocalTestOnly123!")!=null,"admin initialization and authentication");check(cust.authenticate("admin@marketnest.com","LocalTestOnly123!")==null,"customer endpoint refuses admin credentials");
  check(value(ctx,"SELECT COUNT(*) FROM products")==14,"14 original products");
  check(cust.registerWithBilling("Demo","User","smoke@example.invalid",PasswordUtil.hash("DemoPass123!"),details("TEST_APPROVE")),"registration with billing");
  check(!cust.register("Duplicate","User","smoke@example.invalid",PasswordUtil.hash("DemoPass123!")),"duplicate rejection");
  Customer c=cust.authenticate("smoke@example.invalid","DemoPass123!");check(c!=null,"customer login");int id=c.getCustomerId();check(cust.authenticate("smoke@example.invalid","wrong")==null,"wrong password rejected");
  check(admin.getUserById(id).getShippingAddress().getStreet().equals("Demo Street"),"admin sees new customer and shipping address");
  check(new BillingDao(ctx).find(id).payment.testToken.equals("TEST_APPROVE"),"billing round trip");
  check(cust.updateProfile(id,"Updated","User","smoke@example.invalid","416-555-0100"),"profile update");check(admin.getUserById(id).getFirstName().equals("Updated"),"admin sees updated customer");
  long stock=value(ctx,"SELECT quantity FROM products WHERE product_id=6"), count=value(ctx,"SELECT COUNT(*) FROM orders"), logs=value(ctx,"SELECT COUNT(*) FROM inventory_log");
  try {orders.place(id,Map.of(6,2),details("TEST_DECLINE"),19998);throw new AssertionError("decline");}catch(CustomerOrderDao.Rejected e){check(e.status==402,"declined payment");}
  check(value(ctx,"SELECT quantity FROM products WHERE product_id=6")==stock && value(ctx,"SELECT COUNT(*) FROM orders")==count,"decline does not alter stock or orders");
  long orderId=orders.place(id,Map.of(6,2),details("TEST_APPROVE"),19998);
  check(value(ctx,"SELECT quantity FROM products WHERE product_id=6")==stock-2,"checkout reduces stock");check(value(ctx,"SELECT COUNT(*) FROM inventory_log")==logs+1,"checkout logs inventory change");check(orders.list(id).size()==1,"customer purchase history");check(orders.find(id,orderId)!=null,"customer order detail");check(orders.find(id+100,orderId)==null,"other customer cannot read order");check(sales.getOrderById((int)orderId).getTotal()==199.98,"admin sales reads same order and total");check(admin.getUserById(id).getOrderCount()==1,"admin sees order count");
  try(Connection con=DatabaseConnection.getConnection(ctx);Statement s=con.createStatement()){s.execute("CREATE TRIGGER smoke_fail BEFORE INSERT ON inventory_log BEGIN SELECT RAISE(ABORT, 'test'); END");}
  try {orders.place(id,Map.of(6,1),details("TEST_APPROVE"),9999);throw new AssertionError("rollback");}catch(SQLException expected){check(value(ctx,"SELECT quantity FROM products WHERE product_id=6")==stock-2 && value(ctx,"SELECT COUNT(*) FROM orders")==count+1,"rollback on inventory-log failure");}
  check(admin.setActive(id,false),"admin disables customer");check(cust.authenticate("smoke@example.invalid","DemoPass123!")==null && cust.findById(id)==null && orders.find(id,orderId)==null,"disabled customer loses access");
  try(Connection con=DatabaseConnection.getConnection(ctx);Statement s=con.createStatement();ResultSet r=s.executeQuery("PRAGMA foreign_key_check")){check(!r.next(),"foreign key integrity");}
 }
}
