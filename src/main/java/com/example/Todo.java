package com.example;

import java.util.Date;

public class Todo {
    int id;
    String title;
    String description;
    Date createdDate;

    @Override
    public String toString(){
        String strResult = "I need to " + title + ".\n"; 
        strResult += "In detail I need to " + description + ".\n";
        strResult += "And i need to it on " + createdDate + ".";
        return strResult;
    }
}
