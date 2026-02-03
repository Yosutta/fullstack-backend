package com.example;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import com.google.gson.*;

@WebServlet("/api")
public class HelloServlet extends HttpServlet{
    Gson gson = new Gson();

    protected void doGet(HttpServletRequest request, HttpServletResponse response){
        try{
            response.getWriter().write("Hello from WebServlet!");
        }
        catch(IOException e){
            e.printStackTrace();
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response){
        try{
            String requestBody = "";
            
            String line;
            while ((line = request.getReader().readLine()) != null) {
                requestBody += line;
            }

            System.out.println(requestBody);
            // Body requestBodyObject = gson.fromJson(requestBody, Body.class);

            response.setContentType("application/json");
            response.getWriter().write(requestBody.toString());
        }
        catch(IOException e){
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