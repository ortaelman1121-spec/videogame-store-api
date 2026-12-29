# Video Game Store API

A Spring Boot API for browsing games and accessories. Customers can combine category, price and genre filters. Administrators can create, edit and delete categories. MySQL stores the catalog, and the supplied web client displays the results.

## Search in action

The PC Games category returned seven products between $25 and $60 in the demo. Choosing RPG narrowed the results to Cyberpunk 2077 and Baldur’s Gate 3.

![PC Games filtered to RPG titles between $25 and $60](docs/filters.png)

Try the same search with the demo database at [localhost:8080/products?cat=2&minPrice=25&maxPrice=60&subCategory=RPG](http://localhost:8080/products?cat=2&minPrice=25&maxPrice=60&subCategory=RPG).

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

All paths start at `http://localhost:8080`. For admin requests, send a username and password as JSON to `POST /login`. Use the returned token in Insomnia under **Auth → Bearer Token**.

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

Example category body for POST or PUT

```json
{
  "name": "Retro Games",
  "description": "Classic games and vintage consoles."
}
```

Use the ID returned by POST for subsequent requests. A missing category returns 404 on a single-category lookup. A successful DELETE has an empty response body.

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

## Scope

The project builds on the instructor’s starter API and separate website. The work here covers product fixes and category management. Shopping cart, profile editing and checkout are optional phases. The supplied client shows cart controls, but adding a product to the cart is currently unavailable.
