package edu.example.campus.rest;

import edu.example.campus.dto.AnnouncementInput;
import edu.example.campus.dto.Views;
import edu.example.campus.model.Announcement;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.AnnouncementService;
import edu.example.campus.ws.AnnouncementSocket;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Headmaster: school-wide announcements (also announced on the public WebSocket page). */
@Path("/admin/announcements")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("HEADMASTER")
@RequestScoped
public class AdminAnnouncementResource {
    @Inject private AnnouncementService service;

    @POST
    public Response publish(@Valid AnnouncementInput input) {
        if (input == null) throw new InputProblem("JSON announcement body is required");
        Announcement created = service.publish(input.getTitle(), input.getMessage());
        // Optional, best-effort, same-server notification AFTER managed transaction returns.
        AnnouncementSocket.broadcastTitle(created.getTitle());
        return Response.status(Response.Status.CREATED).entity(Views.AnnouncementRow.from(created)).build();
    }

    @DELETE @Path("/{id}")
    public Response delete(@PathParam("id") String rawId, @jakarta.ws.rs.core.Context jakarta.ws.rs.core.SecurityContext sc) {
        service.delete(InputRules.positiveId(rawId), sc.getUserPrincipal().getName(), true);
        return Response.noContent().build();
    }
}
