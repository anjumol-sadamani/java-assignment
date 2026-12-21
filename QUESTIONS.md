# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
```txt
There are three approaches:
- Store: the class does its own database work (Store.findById(), store.persist()).
- Product: a separate ProductRepository does the database work.
- Warehouse: the business logic is fully separated from the database through
  an interface (WarehouseStore).

I would change Store to use a repository like Product. Right now Store's
database calls can't be mocked, so every test needs a real database. It also
removes Active Record, so there are only two approaches, each used for a clear
reason: a repository for simple CRUD, and Warehouse-style for complex business
logic. It's a small change, and the API and database stay the same.

I wouldn't make everything like Warehouse. It fits Warehouse because it has
real business rules. Store and Product are simple CRUD, so extra layers would
just add classes.

I'd also stop returning database classes directly as JSON. It ties the API to
the database. I hit this with Store's PATCH: stock is an int, so "not sent"
and "0" look the same, and stock can't be set to 0.

I prefer a repository for simple features, Warehouse-style for complex logic,
and no Active Record.
```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
Spec + generated code (Warehouse)

Pros:
- Everyone works from the same contract, so fewer surprises between client
  and server.
- Clients can start early using mock data.
- Documentation comes for free.
- The API doesn't expose database classes.
- Spec and code never drift.

Cons:
- The YAML is extra work to write and keep up to date.
- Extra code to convert between generated classes and our own classes.

Hand-coded, no spec (Product, Store)

Pros:
- Quick and simple.
- Full control over the code.

Cons:
- No documentation: clients have to read the code or guess.
- Changes can break clients without anyone noticing.
- Database classes are sent straight out as JSON, which caused the Store
  PATCH stock problem.

My preference:
Every API should have a spec. For APIs other teams use, write the YAML first.
For small internal APIs, hand-coding is fine, but generate the spec from the
code.
```
----
3. Given the need to balance thorough testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
I'd focus testing where bugs would hurt most:
- Unit tests: most of the effort goes here, on the warehouse rules (capacity,
  stock, location limits, replace). They're fast and that's where the logic is.
- Integration tests with a real database: for things mocks can't prove. For
  example, the legacy system is only called after a successful save, and
  replace is undone if create fails.
- A few end-to-end tests: to check the packaged app works.

To keep tests useful over time, I'd make sure we get feedback from the tests
whenever we change code:
- Run all tests in CI on every change, so a broken change is caught before
  it's merged.
- Write tests that check real results, not just that the code ran, so they
  actually fail when the logic breaks.
- Add a test for every bug fix, so the bug can't come back.
```