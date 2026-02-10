package com.example.products;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/products")
public class Products {
    
    @GetMapping("")
    public String getAllProducts(){
        return "Returning a list of all products.";
    }

    @GetMapping("/{productId}")
    public String getProductById(@PathVariable("productId") int productId){
        return "Returning product by the id of " + productId + ".";
    }

    @PostMapping("")
    public String addProduct(@RequestBody Product body){
        return "Successfully added a new product";
    }

    @PutMapping("/{productId}")
    public String editProductById(@PathVariable("productId") int productId, @RequestBody Product body){
        return "Successfully edited the product with the id of " + productId + ".";
    }

    @DeleteMapping("/{productId}")
    public String deleteProductById(@PathVariable("productId") int productId){
        return "Successfully deleted the product with the id of " + productId + ".";
    }
}
