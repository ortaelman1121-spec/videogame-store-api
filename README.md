# Video Game Store API

A Spring Boot API for browsing games and accessories and saving a shopping cart between visits. Customers can combine category, price and genre filters. Administrators can create, edit and delete categories. MySQL stores the catalog, and the supplied web client displays the results.

## Search in action

The PC Games category returned seven products between $25 and $60 in the demo. Choosing RPG narrowed the results to Cyberpunk 2077 and Baldur’s Gate 3.

![PC Games filtered to RPG titles between $25 and $60](docs/filters.png)

Try the same search with the demo database at [localhost:8080/products?cat=2&minPrice=25&maxPrice=60&subCategory=RPG](http://localhost:8080/products?cat=2&minPrice=25&maxPrice=60&subCategory=RPG).

## Shopping cart

Customers can add games, change quantities and clear their cart. The controller uses the signed-in username to look up the account ID. MySQL stores one row per product in that account’s cart. Adding the same game again increases its quantity.

![Cart showing Zelda, God of War and Halo Infinite with one copy each](docs/cart.png)

I added these three games, signed out and signed back in with the same account. All three were still there. After I clicked **Clear** and refreshed the page, the cart stayed empty.

## How a request reaches the database

This diagram follows a request for products in a single category. Spring converts the returned product list into a JSON array for the client.

```mermaid
flowchart TD
    A["Web client or Insomnia"] -->|"GET /categories/1/products"| B["CategoriesController"]
    B -->|"listByCategoryId(1)"| C["ProductService"]
    C -->|"findByCategoryId(1)"| D["ProductRepository"]
    D -->|"Spring Data JPA"| E[("MySQL videogamestore")]
    E -->|"Matching rows"| D
    D -->|"Product list"| C
    C -->|"Product list"| B
    B -->|"200 OK and JSON array"| A
```

For category details, the controller calls `CategoryService` and `CategoryRepository`. For an update, the service loads the existing category and changes its name and description while preserving its ID.

## Run locally

1. Install JDK 17 and MySQL. Open the folder containing `pom.xml` in IntelliJ as a Maven project.
2. For a **new local demo database only**, review and run `database/create_database_videogamestore.sql` in MySQL Workbench. **The script drops and recreates the database.** Skip this step if your database is already set up.
3. Check that `src/main/resources/application.properties` points to `videogamestore`. In the IntelliJ run configuration for `ECommerceApplication`, set `DB_USERNAME`, `DB_PASSWORD` and `JWT_SECRET` locally. Use the signing key format expected by the starter project. Keep actual values and login tokens out of Git.
4. Run `ECommerceApplication`. Open [the category list](http://localhost:8080/categories) to check the API on port 8080.
5. To use the separately supplied frontend, open `capstone-client-videogamestore` in a second IntelliJ window. Open `index.html` with **Open in Browser** while the API runs. The demo used IntelliJ’s HTTP server on port 63342.

## API reference

All paths start at `http://localhost:8080`. For cart and admin requests, send a username and password as JSON to `POST /login`. Use the returned token in Insomnia under **Auth → Bearer Token**.

| Method | Path | Purpose | Success |
|---|---|---|---|
| GET | `/categories` | List categories | 200 |
| GET | `/categories/{id}` | Get a single category | 200 |
| GET | `/categories/{categoryId}/products` | List products in a category | 200 |
| POST | `/categories` | Create a category as admin | 201 |
| PUT | `/categories/{id}` | Edit a category as admin | 200 |
| DELETE | `/categories/{id}` | Delete a category as admin | 204 |
| GET | `/products` | Search by cat, minPrice, maxPrice and subCategory | 200 |
| GET | `/products/{id}` | Get a single product | 200 |
| PUT | `/products/{id}` | Update a product as admin, including stock | 200 |

### Shopping cart endpoints

Each request requires a bearer token and returns the signed-in user’s updated cart, including product details, quantities, line totals and the cart total.

| Method | Path | Request body | Result |
|---|---|---|---|
| GET | `/cart` | None | 200 · Current cart |
| POST | `/cart/products/{productId}` | None | 201 · Add one copy |
| PUT | `/cart/products/{productId}` | `{"quantity": 3}` | 200 · Set quantity for an existing item |
| DELETE | `/cart` | None | 200 · Empty cart |

For example, sending POST twice for product 1 in an empty cart gives two copies. Sending the PUT example next changes the quantity to three. A quantity below one returns 400.

### Example category body for POST or PUT

```json
{
  "name": "Retro Games",
  "description": "Classic games and vintage consoles."
}
```

Use the ID returned by POST for subsequent requests. A missing category returns 404 on a single-category lookup. A successful category DELETE has an empty response body.

![Insomnia shows GET categories returning 200 and three categories](docs/categories.png)

## Two bugs and how I tested the fixes

### Product search excluded 38 items

An unfiltered request returned 25 products. Grouping the 63 database rows by `featured` showed that exactly 25 were featured. I found an unconditional `.filter(Product::isFeatured)` in `ProductService.search` and removed it. An unfiltered request then returned all 63 products in my local database.

The price and genre checks still apply when a customer supplies them.

```java
return products.stream()
        .filter(p -> minPrice == null || p.getPrice().compareTo(minPrice) >= 0)
        .filter(p -> maxPrice == null || p.getPrice().compareTo(maxPrice) <= 0)
        .filter(p -> subCategory == null || subCategory.equalsIgnoreCase(p.getSubCategory()))
        .toList();
```

Each line lets a product through when the filter is absent or the product matches. The price comparisons include both endpoints. The JUnit test uses one featured product and one regular product so it can catch the original bug even if the catalog changes.

### Product edits left stock unchanged

A PUT request returned 200, but a fresh GET still showed 50 units after I requested 75. The update method omitted `existing.setStock(product.getStock());` before saving. After adding it, the JUnit test passed and a fresh GET returned 75.

## Repeat the checks

Run `ProductServiceTest` in IntelliJ or use `./mvnw -Dtest=ProductServiceTest test` in Git Bash. The two tests use Mockito to simulate repository calls. The Insomnia checks below exercise the running API.

| Check | Expected result with the demo data |
|---|---|
| GET /categories | Three original categories after demo cleanup |
| GET /categories/1/products | 21 products, all with categoryId 1 |
| GET /products?cat=1&subCategory=Racing | Two matching games |
| POST /categories with no token | 401 |
| POST /categories with a customer token | 403 |
| Admin creates, updates and deletes a temporary category | 201, 200 and 204, followed by 404 on GET |

Counts reflect the local demo data and can change when records are added or removed.

## Insomnia results

| Test folder | Checks passed |
|---|---:|
| Setup and authentication | 7/7 |
| Phase 1 · Categories | 36/36 |
| Phase 2 · Product search and stock updates | 26/26 |
| Phase 3 · Shopping cart | 37/37 |
| **Total** | **106/106** |

These results come from local runs of the supplied Capstone 3 API Tests collection. The checks include expected errors, such as a 401 response when a visitor requests a cart without logging in.

Use a disposable demo database when running the collection. Some requests change product data or clear the test account’s cart.

## Scope and future versions

I built on the instructor’s starter API and tested it with the supplied web client. The current version covers categories, product search and updates, and the shopping cart. I would prioritize the following additions.

1. **Checkout.** Save an order and its line items in one transaction. Clear the cart only after the order saves successfully.
2. **Order history.** Let customers review past purchases by retrieving orders for the signed-in account.
3. **Profile editing.** Add GET and PUT endpoints for the signed-in customer’s profile so customers can keep contact details current.
