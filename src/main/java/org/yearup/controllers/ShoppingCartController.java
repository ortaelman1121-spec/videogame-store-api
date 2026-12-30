package org.yearup.controllers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.ShoppingCartItem;
import org.yearup.models.ShoppingCart;
import org.yearup.models.User;
import org.yearup.service.ShoppingCartService;
import org.yearup.service.UserService;

import java.security.Principal;

// convert this class to a REST controller
// only logged in users should have access to these actions
@RestController
@RequestMapping("/cart")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class ShoppingCartController
{
    // a shopping cart controller depends on the service layer
    private ShoppingCartService shoppingCartService;
    private UserService userService;
    @Autowired
    public ShoppingCartController(ShoppingCartService shoppingCartService,
                                  UserService userService)
    {
        this.shoppingCartService = shoppingCartService;
        this.userService = userService;
    }



    // each method in this controller requires a Principal object as a parameter
    @GetMapping
    public ShoppingCart getCart(Principal principal)
    {
        // get the currently logged in username
        String userName = principal.getName();
        // find database user by username
        User user = userService.getByUserName(userName);
        int userId = user.getId();

        // use the shoppingCartService to get all items in the cart and return the cart
        return shoppingCartService.getByUserId(userId);
    }

    // add a POST method to add a product to the cart - the url should be
    @PostMapping("/products/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ShoppingCart addProduct(@PathVariable int productId,
                                   Principal principal)
    {
        // get the currently logged-in username
        String userName = principal.getName();

        // find the user's database ID
        User user = userService.getByUserName(userName);
        int userId = user.getId();

        // add the product and return the updated cart
        return shoppingCartService.addProduct(userId, productId);
    }
    // https://localhost:8080/cart/products/15  (15 is the productId to be added)
    // return the updated cart with status 201 Created


    // add a PUT method to update an existing product in the cart - the url should be
    @PutMapping("/products/{productId}")
    public ShoppingCart updateQuantity(@PathVariable int productId,
                                       @RequestBody ShoppingCartItem item,
                                       Principal principal)
    {
        // get the currently logged-in username
        String userName = principal.getName();

        // find the user's database ID
        User user = userService.getByUserName(userName);
        int userId = user.getId();

        // prevent invalid quantities
        if (item.getQuantity() < 1)
        {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        // update the quantity and return the updated cart
        return shoppingCartService.updateQuantity(
                userId, productId, item.getQuantity());
    }
    // https://localhost:8080/cart/products/15  (15 is the productId to be updated)
    // the BODY should be a ShoppingCartItem - quantity is the only value that will be updated; return the cart (200 OK)


    // add a DELETE method to clear all products from the current users cart
    @DeleteMapping
    public ShoppingCart clearCart(Principal principal)
    {
        // get the currently logged-in username
        String userName = principal.getName();

        // find the user's database ID
        User user = userService.getByUserName(userName);
        int userId = user.getId();

        // clear all products from the user's cart
        return shoppingCartService.clearCart(userId);
    }
    // https://localhost:8080/cart  - return the (now empty) cart so the front end can refresh it (200 OK)

}
