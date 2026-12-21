package com.fulfilment.application.monolith.fulfilment.adapters.restapi;

import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentConflictException;
import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentNotFoundException;
import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentRuleViolationException;
import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.AssignFulfilmentOperation;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentStore;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.jboss.logging.Logger;

@Path("fulfilment")
@Produces("application/json")
@Consumes("application/json")
public class FulfilmentResource {

  private static final Logger LOGGER = Logger.getLogger(FulfilmentResource.class);

  @Inject FulfilmentStore fulfilmentStore;

  @Inject AssignFulfilmentOperation assignFulfilmentOperation;

  @GET
  public List<FulfilmentAssignment> list() {
    return fulfilmentStore.getAll();
  }

  @POST
  @Transactional
  public Response assign(@NotNull @Valid FulfilmentRequest request) {
    var assignment =
        new FulfilmentAssignment(
            request.storeId(), request.productId(), request.warehouseBusinessUnitCode());
    try {
      assignFulfilmentOperation.assign(assignment);
    } catch (FulfilmentNotFoundException e) {
      throw new WebApplicationException(e.getMessage(), 404);
    } catch (FulfilmentConflictException e) {
      throw new WebApplicationException(e.getMessage(), 409);
    } catch (FulfilmentRuleViolationException e) {
      LOGGER.warnf("Fulfilment assignment rejected: %s", e.getMessage());
      throw new WebApplicationException(e.getMessage(), 400);
    }
    return Response.status(201).entity(assignment).build();
  }
}
