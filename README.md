# Java Code Assignment

This is a short code assignment that explores various aspects of software development, including API implementation, documentation, persistence layer handling, and testing.

## About the assignment

You will find the tasks of this assignment on [CODE_ASSIGNMENT](CODE_ASSIGNMENT.md) file

## About the code base

This is based on https://github.com/quarkusio/quarkus-quickstarts

### Requirements

To compile and run this demo you will need:

- JDK 17+

In addition, you will need either a PostgreSQL database, or Docker to run one.

### Configuring JDK 17+

Make sure that `JAVA_HOME` environment variables has been set, and that a JDK 17+ `java` command is on the path.

## Building the demo

Execute the Maven build on the root of the project:

```sh
./mvnw package
```

## Running the demo

### Live coding with Quarkus

The Maven Quarkus plugin provides a development mode that supports
live coding. To try this out:

```sh
./mvnw quarkus:dev
```

In this mode you can make changes to the code and have the changes immediately applied, by just refreshing your browser.

    Hot reload works even when modifying your JPA entities.
    Try it! Even the database schema will be updated on the fly.

## (Optional) Run Quarkus in JVM mode

When you're done iterating in developer mode, you can run the application as a conventional jar file.

First compile it:

```sh
./mvnw package
```

Next we need to make sure you have a PostgreSQL instance running (Quarkus automatically starts one for dev and test mode). To set up a PostgreSQL database with Docker:

```sh
docker run -it --rm=true --name quarkus_test -e POSTGRES_USER=quarkus_test -e POSTGRES_PASSWORD=quarkus_test -e POSTGRES_DB=quarkus_test -p 15432:5432 postgres:13.3
```

Connection properties for the Agroal datasource are defined in the standard Quarkus configuration file,
`src/main/resources/application.properties`.

Then run it:

```sh
java -jar ./target/quarkus-app/quarkus-run.jar
```
    Have a look at how fast it boots.
    Or measure total native memory consumption...


## See the demo in your browser

Navigate to:

<http://localhost:8080/index.html>

Have fun, and join the team of contributors!

## Troubleshooting

Using **IntelliJ**, in case the generated code is not recognized and you have compilation failures, you may need to add `target/.../jaxrs` folder as "generated sources".

## Assumptions

- `PATCH /store/{id}` only changes the fields you send. Stock is an `int`, so "not sent" and `0` look the same. Because of this, PATCH can't set stock to `0`. Use PUT for that.
- `POST /warehouse` returns `200` instead of `201`. The code generator doesn't copy status codes from the OpenAPI file, so the default `200` is used. Fixing this would need a change to the spec or the generator.
- `/warehouse/{id}` uses the database id. GET only returns active warehouses. An unknown, non-numeric or already archived id returns `404`.
- Replace (`POST /warehouse/{businessUnitCode}/replacement`) takes the business unit code from the URL. A code in the request body is ignored.
## Bonus: fulfilment (warehouse → product → store)

- `POST /fulfilment` with `{ "storeId": 1, "productId": 2, "warehouseBusinessUnitCode": "MWH.001" }` links a warehouse to a product for a store. `GET /fulfilment` lists all links.
- Responses: `201` created, `400` missing field or a limit is reached, `404` unknown store, product or warehouse (archived warehouses count as unknown), `409` the same link already exists.
- Missing or blank fields are rejected by Bean Validation, so that `400` uses Quarkus' validation error format instead of the `{"error": ...}` format of the other errors.
- The warehouse is referenced by its business unit code, not its id. A replaced warehouse keeps the same code, so the replacement keeps its links.
- Links to an archived warehouse are kept but do not count towards the limits.
- Known limitation: the three limits are checked before saving. Two requests at the same moment can both pass the check and go over a limit. Only an exact duplicate link is blocked, by a unique constraint. A fix would lock the store and warehouse rows before counting.
- Known limitation: store and product are stored as plain ids without a foreign key. Deleting a store or product leaves its links behind.
