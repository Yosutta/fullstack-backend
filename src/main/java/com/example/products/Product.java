package com.example.products;

public class Product {
    String name;
    String description;
    int expiryWarningDays;
    int minQuantityThreshold;

    @Override
    public String toString(){
        return "a product";
    }
}
