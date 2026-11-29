package edu.example.campus.rest;

import edu.example.campus.dto.Inputs;
import edu.example.campus.dto.Views;
import edu.example.campus.model.AppUser;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.service.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

/** The signed-in person: who am I, and change my own password. */
@Path("/me")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequestScoped
public class MeResource {
    @Inject private UserService users;

    @GET
    public Views.Me me(@Context SecurityContext security) {
        AppUser user = users.find(security.getUserPrincipal().getName());
        if (user == null) throw ApiProblem.unauthorized("NO_ACCOUNT", "account does not exist");
        return new Views.Me(user.getUsername(), user.getFullName(), user.getRole().name());
    }

    @POST @Path("/password")
    public Response changePassword(Inputs.PasswordChange input, @Context SecurityContext security) {
        if (input == null) throw new InputProblem("JSON body is required");
        users.changeOwnPassword(security.getUserPrincipal().getName(), input.currentPassword(), input.newPassword());
        return Response.noContent().build();
    }
}
