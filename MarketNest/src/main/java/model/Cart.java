package model;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.http.HttpSession;

/** Stores only product IDs and quantities in the server-side session. */
public class Cart implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String SESSION_KEY = "marketnestCart";
    private final Map<Integer, Integer> quantities = new LinkedHashMap<>();

    public static Cart fromSession(HttpSession session) {
        synchronized (session) {
            Cart cart = (Cart) session.getAttribute(SESSION_KEY);
            if (cart == null) {
                cart = new Cart();
                session.setAttribute(SESSION_KEY, cart);
            }
            return cart;
        }
    }
    public synchronized Map<Integer, Integer> snapshot() {
        return new LinkedHashMap<>(quantities);
    }
    public synchronized int quantity(int id) { return quantities.getOrDefault(id, 0); }
    public synchronized void set(int id, int quantity) {
        if (quantity <= 0) quantities.remove(id);
        else quantities.put(id, quantity);
    }
    public synchronized void clear() { quantities.clear(); }
}
