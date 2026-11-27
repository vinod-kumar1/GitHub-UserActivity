package API;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.json.JSONString;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import javax.swing.plaf.nimbus.State;
import java.sql.*;

import java.io.IOException;

import java.net.URI;
import java.util.*;


class APIHanlder<T> {
    public void printTable(HashMap<String, ArrayList<T>> map) {
        if (map.isEmpty()) return;

        // header
        System.out.println(String.join("\t", map.keySet()));

        // number of rows = size of any one column list
        int rows = map.values().iterator().next().size();

        for (int i = 0; i < rows; i++) {
            StringBuilder sb = new StringBuilder();
            for (ArrayList<T> column : map.values()) {
                sb.append(column.get(i)).append("\t");
            }
            System.out.println(sb);
        }
    }

    public void handleGet(HttpExchange ex, Statement sql) throws IOException {
        HashMap<String, ArrayList<String>> map = new HashMap<>();

        if (ex.getRequestURI().getPath().equals("/products")) {

            try {

                System.out.println("Products table");

                ResultSet res = sql.executeQuery("select * from products");
                ResultSetMetaData rsmd = res.getMetaData();
                int cols = rsmd.getColumnCount();

                for (int i = 1; i <= cols; i++) map.put(rsmd.getColumnName(i), new ArrayList<>());

                while (res.next()) {
                    for (String key : map.keySet()) {
                        map.get(key).add(res.getString(key));
                    }
                }
            } catch (SQLException err) {
                System.out.println(err.getMessage());
            }
        }

        ObjectMapper obj = new ObjectMapper();
        byte[] response = obj.writeValueAsString(map).getBytes();
        ex.getResponseHeaders().set("Content-Type", "application/json ; CHARSET = utf-8");
        ex.sendResponseHeaders(200, response.length);
        ex.getResponseBody().write(response);

        ex.close();
    }

    public void handlePost(HttpExchange ex, Statement driver) throws SQLException {
        if (ex.getRequestURI().getPath().equals("/products")) {
            System.out.println("create");
            URI url = ex.getRequestURI();
            String arr[] = url.getQuery().split("&");
            if (arr.length > 2) return;

            ObjectMapper obj = new ObjectMapper();
            HashMap<String, String> map = obj.readValue(ex.getRequestBody(), new TypeReference<HashMap<String, String>>() {
            });
            ArrayList<String> keys = new ArrayList<>(List.of("("));
            ArrayList<String> vals = new ArrayList<>(List.of("("));

            for (Map.Entry<String, String> item : map.entrySet()) {
                keys.add(item.getKey());
                vals.add(item.getValue());
            }
            keys.add(")");
            vals.add(")");
            String query = "insert into products ";
            query += keys + " " + vals + ";";
            byte[] res = "{'status : 201'}".getBytes();

            try {
                driver.executeQuery(query);
                ex.sendResponseHeaders(201, res.length);
                ex.getResponseHeaders().set("Content-Type", "application/json");
                ex.getResponseBody().write(obj.writeValueAsString(res).getBytes());
                ex.close();
            } catch (Exception err) {
                obj.writeValueAsString(err.toString().getBytes());
                System.out.println(err.getMessage());
            }


            System.out.println("req came in : " + ex.getRequestBody());
            ex.close();
        }
    }

    public void handleDelete(HttpExchange ex) {

    }

}


public class CustomHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        APIHanlder apiHanlder = new APIHanlder();
        Statement sql = null;

        try {

            Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/", "root", "Test@1234");
            conn.setCatalog("sakila");
            Statement st = conn.createStatement();


            sql = st;

        } catch (Exception e) {
            System.out.println("DB not connected \n " + e);
            throw new RuntimeException(e);
        }

        if (sql != null) {

            switch (method) {
                case "GET":
                    apiHanlder.handleGet(exchange, sql);
                case "POST":
                    try {
                        apiHanlder.handlePost(exchange, sql);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                case "DELETE":
                    apiHanlder.handleDelete(exchange);
            }
        }


    }
}