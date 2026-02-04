package com.example;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.*;
import java.lang.*;
import com.google.gson.*;

@WebServlet("/api")
public class HelloServlet extends HttpServlet{
    Gson gson = new Gson();
    static Connection dbConn;

    static{
        try{
            Class.forName("org.postgresql.Driver");
            dbConn = DriverManager.getConnection("jdbc:postgresql://localhost:5433/postgres",
         "postgres",
         "postgres");
        }
        catch(SQLException e){
            e.printStackTrace();
        }
        catch(ClassNotFoundException e){
            e.printStackTrace();
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response){
        try{
            String requestBody = "";
            
            String line;
            while ((line = request.getReader().readLine()) != null) {
                requestBody += line;
            }

            System.out.println(requestBody);
            Todo requestBodyObject = gson.fromJson(requestBody, Todo.class);
            System.out.println(gson.toJson(requestBodyObject));

            response.setContentType("application/json");
            response.getWriter().println(requestBodyObject.title);
            response.getWriter().println(requestBodyObject.description);
            response.getWriter().println(requestBodyObject.createdDate);
        }
        catch(IOException e){
            e.printStackTrace();
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response){
        try{
                PreparedStatement st = dbConn.prepareStatement("SELECT * from todo;");
                ResultSet rs = st.executeQuery();

                while(rs.next()){
                    System.out.println(rs.getString("title"));
                    System.out.println(rs.getString("description"));
                    System.out.println(rs.getString("createdDate"));
                }

                rs.close();
                st.close();
        }
        catch(SQLException e){
            e.printStackTrace();
        }
    }

    protected void doPut(HttpServletRequest request, HttpServletResponse response){
        try{
            response.getWriter().write("PUT request received! I am PUTING so hard right now!");
        }
        catch(IOException e){
            e.printStackTrace();
        }
    }

    protected void doDelete(HttpServletRequest request, HttpServletResponse response){
        try{
            response.getWriter().write("DELETE request received!");
        }
        catch(IOException e){
            e.printStackTrace();
        }
    }
}