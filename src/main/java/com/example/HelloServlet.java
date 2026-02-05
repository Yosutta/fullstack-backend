package com.example;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.*;
import java.util.*;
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
            if(request.getParameter("id") != null){
                int todoId = Integer.parseInt(request.getParameter("id"));

                String sqlStatement = "SELECT * FROM public.todo WHERE id = ?;";
                PreparedStatement st = dbConn.prepareStatement(sqlStatement);
                st.setInt(1, todoId);
                ResultSet rs = st.executeQuery();
    
                Todo foundTodo = new Todo();
                if(rs.next()){
                    foundTodo.id = rs.getInt("id");
                    foundTodo.title = rs.getString("title");
                    foundTodo.description = rs.getString("description");
                    foundTodo.createdDate = rs.getDate("createddate");

                    response.setContentType("application/json");
                    response.getWriter().println(gson.toJson(foundTodo));
                }
                else{
                    response.setStatus(404);
                    response.getWriter().println(String.format("Todo with the id of %s not found.", todoId));
                }

                rs.close();
                st.close();            
            }
            else{
                PreparedStatement st = dbConn.prepareStatement("SELECT * from todo;");
                ResultSet rs = st.executeQuery();
    
                List<Todo> todos = new ArrayList<>();
                while(rs.next()){
                    Todo todo = new Todo();
                    todo.id = rs.getInt("id");
                    todo.title = rs.getString("title");
                    todo.description = rs.getString("description");
                    todo.createdDate = rs.getDate("createddate");
                    todos.add(todo);
                }

                response.setContentType("application/json");
                response.getWriter().println(gson.toJson(todos));

                rs.close();
                st.close();            
            }
    }
        catch(IOException e){
            e.printStackTrace();
        }
        catch (SQLException e){
            e.printStackTrace();
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response){
        try{
            // Reading request body line by line
            String requestBody = "";
            String line;
            while ((line = request.getReader().readLine()) != null) {
                requestBody += line;
            }

            // Assign data to an object through gson using an appropriate class
            Todo requestBodyObject = gson.fromJson(requestBody, Todo.class);

            // Prepare INSERT SQL statement for insert
            String sqlStatement = "INSERT INTO public.todo (title, description, createddate) VALUES (?, ?, CURRENT_TIMESTAMP);";
            PreparedStatement st = dbConn.prepareStatement(sqlStatement);
            st.setString(1, requestBodyObject.title);
            st.setString(2, requestBodyObject.description);
            int rowsUpdated = st.executeUpdate();

            if (rowsUpdated < 1){
                response.setStatus(500);
                response.getWriter().println("Error adding this item to the database");
            }
            else{
                response.setStatus(200);
                response.getWriter().println("Successfully added this item to the database");
            }
            
            st.close();
        }
        catch(IOException e){
            e.printStackTrace();
        }
        catch(SQLException e){
            e.printStackTrace();
        }
    }

    protected void doPut(HttpServletRequest request, HttpServletResponse response){
        try{
            // Check if id is null
            if(request.getParameter("id") == null){
                response.setStatus(400);
                response.getWriter().println("Please enter an appropriate id");
            }
            else{
                int todoId = Integer.parseInt(request.getParameter("id"));

                String sqlStatement = "SELECT * FROM public.todo WHERE id = ?;";
                PreparedStatement st = dbConn.prepareStatement(sqlStatement);
                st.setInt(1, todoId);
                ResultSet rs = st.executeQuery();

                // Check if provided id exist its todo in the database
                if(!rs.next()){
                    response.setStatus(404);
                    response.getWriter().println(String.format("Todo with the id of %s not found.", todoId));
                }
                // Editing existing to with body data 
                else{
                    String requestBody = "";
                    String line;
                    while ((line = request.getReader().readLine()) != null) {
                        requestBody += line;
                    }
                    System.out.println(requestBody);
                    Todo requestBodyObject = gson.fromJson(requestBody, Todo.class);

                    String updateSqlStatement = "UPDATE public.todo SET title = ?, description = ? WHERE id = ?;";
                    PreparedStatement updateSt = dbConn.prepareStatement(updateSqlStatement);
                    updateSt.setString(1, requestBodyObject.title);
                    updateSt.setString(2, requestBodyObject.description);
                    updateSt.setInt(3, todoId);
                    
                    int updateResult = updateSt.executeUpdate();

                    if(updateResult != 1){
                        response.setStatus(500);
                        response.getWriter().println("Update failed. For some reason we don't know...");
                    }
                    else{       
                        response.setStatus(200);
                        response.getWriter().println("Successfully updated todo with the id of " + todoId + ".");
                    }

                    updateSt.close();
                }

                rs.close();
                st.close();
            }
        }
        catch(IOException e){
            e.printStackTrace();
        }
        catch(SQLException e){
            e.printStackTrace();
        }
    }

    protected void doDelete(HttpServletRequest request, HttpServletResponse response){
        try{
             // Check if id is null
            if(request.getParameter("id") == null){
                response.setStatus(400);
                response.getWriter().println("Please enter an appropriate id");
            }
            else{
                int todoId = Integer.parseInt(request.getParameter("id"));
                
                String sqlStatement = "SELECT * FROM public.todo WHERE id = ?;";
                PreparedStatement st = dbConn.prepareStatement(sqlStatement);
                st.setInt(1, todoId);
                ResultSet rs = st.executeQuery();

                // Check if provided id exist its todo in the database
                if(!rs.next()){
                    response.setStatus(404);
                    response.getWriter().println(String.format("Todo with the id of %s not found.", todoId));
                }
                // Delete todo
                else{
                    String deleteSqlStatement = "DELETE from public.todo WHERE id = ?;";
                    PreparedStatement deleteSt = dbConn.prepareStatement(deleteSqlStatement);
                    deleteSt.setInt(1, todoId);
                    int deleteResult = deleteSt.executeUpdate();

                    if(deleteResult != 1){
                        response.setStatus(500);
                        response.getWriter().println("Delete failed. For some reason we don't know...");
                    }
                    else{       
                        response.setStatus(200);
                        response.getWriter().println("Successfully deleted todo with the id of " + todoId + ".");
                    }

                    deleteSt.close();
                }

                rs.close();
                st.close();
            }
        }
        catch(IOException e){
            e.printStackTrace();
        }
        catch(SQLException e){
            e.printStackTrace();
        }
    }
}