package org.yearup.service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.yearup.models.CartItem;
import org.yearup.models.Product;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.repository.ShoppingCartRepository;

import java.util.List;

@Service
public class ShoppingCartService
{
    // a shopping cart is built from cart rows plus a product lookup for each row
    private final ShoppingCartRepository shoppingCartRepository;
    private final ProductService productService;

    public ShoppingCartService(ShoppingCartRepository shoppingCartRepository, ProductService productService)
    {
        this.shoppingCartRepository = shoppingCartRepository;
        this.productService = productService;
    }

    public ShoppingCart getByUserId(int userId) {
        // load the user's cart rows, look up each product, and build the ShoppingCart
        //create an empty shopping cart
        ShoppingCart cart = new ShoppingCart();

        //get all cart items belonging to the current user
        List<CartItem> cartItems = shoppingCartRepository.findByUserId(userId);

        //loop through each item stored in the database
        for (CartItem cartItem : cartItems) {
            //find the full product information
            Product product = productService.getById(cartItem.getProductId());

            if (product != null) {
                //create a shopping cart item with the product and quantity
                ShoppingCartItem item = new ShoppingCartItem();
                item.setProduct(product);
                item.setQuantity(cartItem.getQuantity());

                // add the item to the shopping cart
                cart.add(item);
            }

        }

        //return the completed shopping cart!
        return cart;
    }
    // add additional methods here
    public ShoppingCart addProduct(int userId, int productId)
    {
        // check if the product already exists in the user's cart
        CartItem cartItem = shoppingCartRepository
                .findByUserIdAndProductId(userId, productId);

        if (cartItem == null)
        {
            // Create a new cart item
            cartItem = new CartItem();
            cartItem.setUserId(userId);
            cartItem.setProductId(productId);
            cartItem.setQuantity(1);
        }
        else
        {
            // increase the existing quantity by one
            cartItem.setQuantity(cartItem.getQuantity() + 1);
        }

        // save the changes to the database
        shoppingCartRepository.save(cartItem);

        // return the updated shopping cart!
        return getByUserId(userId);
    }

    public ShoppingCart updateQuantity(int userId, int productId, int quantity)
    {
        // find the existing product in the user's cart
        CartItem cartItem = shoppingCartRepository
                .findByUserIdAndProductId(userId, productId);

        // only update the quantity if the product exists in the cart
        if (cartItem != null)
        {
            cartItem.setQuantity(quantity);

            // save the updated quantity to the database
            shoppingCartRepository.save(cartItem);
        }

        // return the updated shopping cart
        return getByUserId(userId);
    }

    @Transactional
    public ShoppingCart clearCart(int userId)
    {
        // delete all items belonging to the current user
        shoppingCartRepository.deleteByUserId(userId);

        // return the empty shopping cart
        return getByUserId(userId);
    }

}
